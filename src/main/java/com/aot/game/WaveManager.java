package com.aot.game;

import com.aot.entity.TitanEntity;
import com.aot.entity.TitanKind;
import com.aot.registry.AotEntities;
import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

import java.util.*;

/**
 * 스테이지/웨이브 진행.
 * 웨이브 시작 → 숲에서 거인이 하나씩 나옴 (보스는 마지막) → 전부 쓰러뜨리면 클리어 → 쉬는 시간 → 다음 웨이브.
 * 10웨이브(보스)를 깨면 스테이지 클리어.
 */
public class WaveManager {
	public static final String TAG = "aot_wave";

	enum Phase { IDLE, SPAWNING, INTERMISSION }

	private record Pending(TitanKind kind, String role) {}

	private static Phase phase = Phase.IDLE;
	private static int stage = 1, wave = 1;
	private static final Deque<Pending> queue = new ArrayDeque<>();
	private static final Set<UUID> alive = new HashSet<>();
	private static final Map<UUID, ServerBossBar> bossBars = new HashMap<>();
	private static int waveTotal = 0;
	private static int timer = 0;
	private static ServerBossBar waveBar;

	public static boolean running() {
		return phase != Phase.IDLE;
	}

	public static String status() {
		if (phase == Phase.IDLE) return "진행 중인 웨이브 없음";
		return "스테이지 " + stage + "-" + wave + " / 남은 거인 " + alive.size() + " / 대기 " + queue.size() + " / 단계 " + phase;
	}

	public static int stageCount() {
		return AotSettings.get().stages.size();
	}

	/** 오류 메시지 또는 null */
	public static String start(MinecraftServer server, int st, int wv) {
		List<AotSettings.Stage> stages = AotSettings.get().stages;
		if (st < 1 || st > stages.size()) return "스테이지는 1~" + stages.size() + " 사이로 정해주세요.";
		if (wv < 1 || wv > stages.get(st - 1).waves.size()) return "웨이브는 1~" + stages.get(st - 1).waves.size() + " 사이로 정해주세요.";
		stop(server, false);
		stage = st;
		wave = wv;
		beginWave(server);
		return null;
	}

	public static void stop(MinecraftServer server, boolean killTitans) {
		phase = Phase.IDLE;
		queue.clear();
		if (killTitans) killAll(server);
		alive.clear();
		for (ServerBossBar b : bossBars.values()) b.clearPlayers();
		bossBars.clear();
		if (waveBar != null) waveBar.clearPlayers();
		waveBar = null;
	}

	public static int killAll(MinecraftServer server) {
		int n = 0;
		for (ServerWorld w : server.getWorlds()) {
			List<Entity> list = new ArrayList<>();
			for (Entity e : w.iterateEntities()) if (e instanceof TitanEntity) list.add(e);
			for (Entity e : list) {
				e.discard();
				n++;
			}
		}
		return n;
	}

	/** 지금 웨이브를 건너뛰고 다음으로 */
	public static void skip(MinecraftServer server) {
		if (phase == Phase.IDLE) return;
		queue.clear();
		for (UUID id : new ArrayList<>(alive)) {
			Entity e = overworld(server).getEntity(id);
			if (e != null) e.discard();
		}
		alive.clear();
		waveCleared(server);
	}

	private static ServerWorld overworld(MinecraftServer server) {
		return server.getWorld(World.OVERWORLD);
	}

	private static void beginWave(MinecraftServer server) {
		AotSettings.Wave w = AotSettings.get().stages.get(stage - 1).waves.get(wave - 1);
		queue.clear();
		List<Pending> normal = new ArrayList<>(), bosses = new ArrayList<>();
		for (AotSettings.Spawn s : w.spawns) {
			TitanKind k = TitanKind.byId(s.titan);
			if (k == null) {
				server.getPlayerManager().broadcast(Text.literal("[aot.json] 모르는 거인 이름: " + s.titan).formatted(Formatting.RED), false);
				continue;
			}
			for (int i = 0; i < s.count; i++) (s.role.equals("normal") ? normal : bosses).add(new Pending(k, s.role));
		}
		Collections.shuffle(normal, new java.util.Random(stage * 100L + wave));
		queue.addAll(normal);
		queue.addAll(bosses);
		waveTotal = queue.size();
		alive.clear();
		phase = Phase.SPAWNING;
		timer = 40;

		if (waveBar == null) waveBar = new ServerBossBar(Text.empty(), BossBar.Color.YELLOW, BossBar.Style.NOTCHED_10);
		for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) waveBar.addPlayer(p);
		updateWaveBar();
		boolean bossWave = !bosses.isEmpty();
		title(server, Text.literal(stage + " - " + wave).formatted(bossWave ? Formatting.RED : Formatting.GOLD, Formatting.BOLD),
				Text.literal(AotSettings.get().stages.get(stage - 1).name + " · 거인 " + waveTotal + "체 접근!").formatted(Formatting.WHITE));
		sound(server, SoundEvents.BLOCK_BELL_USE, 0.7f);
	}

	private static void updateWaveBar() {
		if (waveBar == null) return;
		int left = alive.size() + queue.size();
		waveBar.setName(Text.literal("스테이지 " + stage + "-" + wave + "  ·  남은 거인 " + left + " / " + waveTotal));
		waveBar.setPercent(waveTotal == 0 ? 0 : MathHelper.clamp(left / (float) waveTotal, 0, 1));
	}

	public static void tick(MinecraftServer server) {
		if (phase == Phase.IDLE) return;
		ServerWorld world = overworld(server);
		if (phase == Phase.SPAWNING) {
			if (--timer <= 0 && !queue.isEmpty()) {
				Pending p = queue.poll();
				spawnWaveTitan(world, p);
				timer = Math.max(1, AotSettings.get().spawnIntervalTicks);
			}
			// 살아있는지 확인
			if (server.getTicks() % 10 == 0) {
				alive.removeIf(id -> {
					Entity e = world.getEntity(id);
					boolean dead = e == null || !e.isAlive();
					if (dead) {
						ServerBossBar b = bossBars.remove(id);
						if (b != null) b.clearPlayers();
					}
					return dead;
				});
				updateWaveBar();
			}
			for (Map.Entry<UUID, ServerBossBar> e : bossBars.entrySet()) {
				Entity ent = world.getEntity(e.getKey());
				if (ent instanceof TitanEntity t) e.getValue().setPercent(MathHelper.clamp(t.getHealth() / t.getMaxHealth(), 0, 1));
			}
			if (queue.isEmpty() && alive.isEmpty() && timer <= 0) waveCleared(server);
		} else if (phase == Phase.INTERMISSION) {
			if (timer % 20 == 0 && timer > 0 && timer <= 100) {
				for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList())
					p.sendMessage(Text.literal("다음 웨이브까지 " + (timer / 20) + "초").formatted(Formatting.YELLOW), true);
			}
			if (--timer <= 0) {
				wave++;
				beginWave(server);
			}
		}
	}

	private static void waveCleared(MinecraftServer server) {
		List<AotSettings.Wave> waves = AotSettings.get().stages.get(stage - 1).waves;
		if (wave >= waves.size()) {
			title(server, Text.literal("STAGE " + stage + " CLEAR!").formatted(Formatting.GOLD, Formatting.BOLD),
					Text.literal(AotSettings.get().stages.get(stage - 1).name + " 클리어").formatted(Formatting.WHITE));
			sound(server, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f);
			int next = stage + 1;
			stop(server, false);
			if (next <= stageCount())
				server.getPlayerManager().broadcast(Text.literal("다음 스테이지: /aot start " + next).formatted(Formatting.AQUA), false);
			return;
		}
		title(server, Text.literal("웨이브 클리어!").formatted(Formatting.GREEN, Formatting.BOLD), Text.literal(stage + " - " + wave).formatted(Formatting.WHITE));
		sound(server, SoundEvents.ENTITY_PLAYER_LEVELUP, 1.0f);
		phase = Phase.INTERMISSION;
		timer = Math.max(20, AotSettings.get().intermissionSeconds * 20);
		updateWaveBar();
	}

	private static void spawnWaveTitan(ServerWorld world, Pending p) {
		TitanEntity t = spawn(world, p.kind(), findSpawn(world, p.kind()));
		if (t == null) return;
		t.addCommandTag(TAG);
		alive.add(t.getUuid());
		if (!p.role().equals("normal")) {
			boolean boss = p.role().equals("boss");
			t.setCustomName(Text.literal(p.kind().korean).formatted(boss ? Formatting.RED : Formatting.LIGHT_PURPLE));
			t.setCustomNameVisible(true);
			ServerBossBar bar = new ServerBossBar(Text.literal((boss ? "보스 · " : "중간 보스 · ") + p.kind().korean),
					boss ? BossBar.Color.RED : BossBar.Color.PURPLE, BossBar.Style.NOTCHED_10);
			for (ServerPlayerEntity pl : world.getServer().getPlayerManager().getPlayerList()) bar.addPlayer(pl);
			bossBars.put(t.getUuid(), bar);
			title(world.getServer(), Text.literal(p.kind().korean).formatted(boss ? Formatting.DARK_RED : Formatting.DARK_PURPLE, Formatting.BOLD),
					Text.literal(boss ? "보스 등장!" : "중간 보스 등장!").formatted(Formatting.WHITE));
			sound(world.getServer(), SoundEvents.ENTITY_ENDER_DRAGON_GROWL, 0.6f);
		}
	}

	public static TitanEntity spawn(ServerWorld world, TitanKind kind, Vec3d pos) {
		TitanEntity t = AotEntities.type(kind).create(world);
		if (t == null) return null;
		float yaw = world.getRandom().nextFloat() * 360f;
		AotState st = AotState.get(world.getServer());
		if (st.hasMap) {
			Vec3d c = Vec3d.ofBottomCenter(st.center);
			yaw = (float) (MathHelper.atan2(c.z - pos.z, c.x - pos.x) * 180.0 / Math.PI) - 90f;
		}
		t.refreshPositionAndAngles(pos.x, pos.y, pos.z, yaw, 0f);
		t.setHeadYaw(yaw);
		t.setBodyYaw(yaw);
		world.spawnEntity(t);
		return t;
	}

	/** 숲(성문 쪽 남쪽 반원)에서 빈자리 찾기. 맵이 없으면 첫 플레이어 주변. */
	public static Vec3d findSpawn(ServerWorld world, TitanKind kind) {
		Random r = world.getRandom();
		AotState st = AotState.get(world.getServer());
		if (st.hasMap) {
			BlockPos c = st.center;
			int R = st.radius;
			for (int tries = 0; tries < 16; tries++) {
				double a = (r.nextDouble() - 0.5) * Math.toRadians(110);
				double rad = R + 60 + r.nextDouble() * 50;
				int x = c.getX() + (int) Math.round(Math.sin(a) * rad);
				int z = c.getZ() + (int) Math.round(Math.cos(a) * rad);
				if (clear(world, x, c.getY(), z, kind)) return new Vec3d(x + 0.5, c.getY(), z + 0.5);
			}
			return new Vec3d(c.getX() + 0.5, c.getY(), c.getZ() + R + 60.5);
		}
		List<ServerPlayerEntity> players = world.getPlayers();
		Vec3d base = players.isEmpty() ? Vec3d.ofBottomCenter(world.getSpawnPos()) : players.get(0).getPos();
		double a = r.nextDouble() * Math.PI * 2;
		int x = (int) (base.x + Math.cos(a) * 48), z = (int) (base.z + Math.sin(a) * 48);
		int y = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
		return new Vec3d(x + 0.5, y, z + 0.5);
	}

	private static boolean clear(ServerWorld w, int x, int y, int z, TitanKind k) {
		int hw = (int) Math.ceil(k.width / 2);
		int hh = (int) Math.min(k.height, 20);
		BlockPos.Mutable m = new BlockPos.Mutable();
		for (int dx = -hw; dx <= hw; dx += Math.max(1, hw)) {
			for (int dz = -hw; dz <= hw; dz += Math.max(1, hw)) {
				for (int dy = 1; dy <= hh; dy += 3) {
					m.set(x + dx, y + dy, z + dz);
					if (!w.getBlockState(m).getCollisionShape(w, m).isEmpty() && !w.getBlockState(m).isIn(net.minecraft.registry.tag.BlockTags.LEAVES)) return false;
				}
			}
		}
		return true;
	}

	/** 타겟이 없을 때 걸어갈 곳: 성 밖이면 성문 앞, 성문 근처면 성 안, 성 안이면 광장 */
	public static Vec3d goalFor(TitanEntity t) {
		if (t.getWorld().isClient) return null;
		AotState st = AotState.get(t.getServer());
		if (!st.hasMap) return null;
		BlockPos c = st.center;
		int R = st.radius;
		double lx = t.getX() - c.getX() - 0.5, lz = t.getZ() - c.getZ() - 0.5;
		double d = Math.sqrt(lx * lx + lz * lz);
		Vec3d gateOut = new Vec3d(c.getX() + 0.5, c.getY(), c.getZ() + R + 18);
		Vec3d gateIn = new Vec3d(c.getX() + 0.5, c.getY(), c.getZ() + R - 22);
		Vec3d plaza = new Vec3d(c.getX() + 0.5, c.getY(), c.getZ() + 0.5);
		if (d < R - 8) return plaza;
		boolean nearGate = lz > 0 && Math.abs(lx) < 6 + t.kind().width;
		if (nearGate && lz < R + 22) return gateIn;
		return gateOut;
	}

	private static void title(MinecraftServer server, Text title, Text sub) {
		for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
			p.networkHandler.sendPacket(new TitleFadeS2CPacket(5, 50, 15));
			p.networkHandler.sendPacket(new SubtitleS2CPacket(sub));
			p.networkHandler.sendPacket(new TitleS2CPacket(title));
		}
	}

	private static void sound(MinecraftServer server, SoundEvent ev, float pitch) {
		for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList())
			p.playSoundToPlayer(ev, SoundCategory.MASTER, 1.0f, pitch);
	}

	public static void onJoin(ServerPlayerEntity p) {
		if (waveBar != null) waveBar.addPlayer(p);
		for (ServerBossBar b : bossBars.values()) b.addPlayer(p);
	}
}
