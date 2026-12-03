package com.castlewar.game;

import com.castlewar.mob.CwAttackGoal;
import com.castlewar.mob.MobSetup;
import com.castlewar.net.OpenSummonPayload;
import com.castlewar.registry.CwBlocks;
import com.castlewar.registry.CwItems;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.SkeletonEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.scoreboard.ServerScoreboard;
import net.minecraft.scoreboard.Team;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.village.VillagerProfession;
import net.minecraft.world.GameMode;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** 게임 진행 전체를 담당. */
public class GameManager {
	private static MinecraftServer server;
	private static long tick = 0;
	private static final Map<CwTeam, ServerBossBar> BARS = new EnumMap<>(CwTeam.class);
	private static final Map<UUID, Long> CORE_HIT_COOLDOWN = new HashMap<>();
	private static final List<Scheduled> SCHEDULED = new ArrayList<>();

	private record Scheduled(long at, Runnable task) {}

	public static void onServerStarted(MinecraftServer s) {
		server = s;
		tick = 0;
		SCHEDULED.clear();
		BARS.clear();
		setupScoreboardTeams(s);
	}

	public static void onServerStopped() {
		server = null;
		BARS.clear();
		SCHEDULED.clear();
	}

	public static MinecraftServer server() {
		return server;
	}

	public static ServerWorld overworld() {
		return server.getWorld(World.OVERWORLD);
	}

	public static void schedule(int delayTicks, Runnable r) {
		SCHEDULED.add(new Scheduled(tick + delayTicks, r));
	}

	// ------------------------------------------------------------------ 팀

	public static void setupScoreboardTeams(MinecraftServer s) {
		ServerScoreboard sb = s.getScoreboard();
		for (CwTeam t : CwTeam.values()) {
			Team team = sb.getTeam(t.scoreboardTeam());
			if (team == null) team = sb.addTeam(t.scoreboardTeam());
			team.setColor(t.formatting);
			team.setDisplayName(Text.literal(t.korean + "팀"));
			team.setPrefix(Text.literal("[" + t.korean + "] ").formatted(t.formatting));
			team.setFriendlyFireAllowed(false);
		}
	}

	public static void joinScoreboardTeam(Entity e, CwTeam t) {
		if (server == null) return;
		ServerScoreboard sb = server.getScoreboard();
		Team team = sb.getTeam(t.scoreboardTeam());
		if (team != null) sb.addScoreHolderToTeam(e.getNameForScoreboard(), team);
	}

	public static void setPlayerTeam(ServerPlayerEntity p, CwTeam t) {
		GameState gs = GameState.get(server);
		gs.players.put(p.getUuid(), t);
		gs.markDirty();
		joinScoreboardTeam(p, t);
	}

	public static boolean isTargetablePlayer(ServerPlayerEntity p) {
		return p.isAlive() && !p.isSpectator() && !p.isCreative();
	}

	/** 이 엔티티가 team 의 적인지 (포탑 타겟용) */
	public static boolean isEnemyOf(CwTeam team, Entity e, GameState gs) {
		if (!e.isAlive()) return false;
		if (e instanceof ServerPlayerEntity p) {
			return isTargetablePlayer(p) && gs.teamOf(p.getUuid()) == team.opposite();
		}
		return e.getCommandTags().contains(MobSetup.TAG_MOB) && e.getCommandTags().contains(team.opposite().tag());
	}

	// ------------------------------------------------------------------ 소환

	public static void openSummon(ServerPlayerEntity player, MobKind kind) {
		GameState gs = GameState.get(server);
		CwTeam team = gs.teamOf(player.getUuid());
		if (team == null) {
			player.sendMessage(Text.literal("팀이 없어요! /cw start 또는 /cw team 으로 팀을 정해주세요.").formatted(Formatting.RED), false);
			return;
		}
		CastleData enemy = gs.castle(team.opposite());
		CastleData mine = gs.castle(team);
		if (enemy == null) {
			player.sendMessage(Text.literal("성이 아직 없어요! /cw build 로 먼저 성을 지어주세요.").formatted(Formatting.RED), false);
			return;
		}
		// 내 성에서 상대 성을 바라보는 방향이 화면 위쪽
		Vec3d from = mine != null ? Vec3d.ofCenter(mine.center) : player.getPos();
		Vec3d to = Vec3d.ofCenter(enemy.center);
		float yaw = (float) (MathHelper.atan2(to.z - from.z, to.x - from.x) * (180.0 / Math.PI)) - 90.0f;
		ServerPlayNetworking.send(player, new OpenSummonPayload(kind.ordinal(),
				enemy.center.getX(), enemy.center.getY(), enemy.center.getZ(),
				CastleData.ZONE, CastleData.OUTER, yaw));
	}

	public static void handleSummon(ServerPlayerEntity player, int kindIndex, BlockPos ground) {
		if (kindIndex < 0 || kindIndex >= MobKind.values().length) return;
		MobKind kind = MobKind.values()[kindIndex];
		if (kind.defender()) return;
		GameState gs = GameState.get(server);
		CwTeam team = gs.teamOf(player.getUuid());
		if (team == null) return;
		CastleData enemy = gs.castle(team.opposite());
		if (enemy == null) return;
		ServerWorld world = player.getServerWorld();
		if (!world.isChunkLoaded(ground.getX() >> 4, ground.getZ() >> 4)) return;
		if (!SummonRules.isValid(world, ground, enemy.center.getX(), enemy.center.getZ(), CastleData.ZONE, CastleData.OUTER)) {
			player.sendMessage(Text.literal("거기에는 소환할 수 없어요!").formatted(Formatting.RED), true);
			return;
		}
		if (!player.isCreative()) {
			ItemStack found = null;
			for (int i = 0; i < player.getInventory().size(); i++) {
				ItemStack s = player.getInventory().getStack(i);
				if (s.isOf(CwItems.egg(kind))) {
					found = s;
					break;
				}
			}
			if (found == null) {
				player.sendMessage(Text.literal(kind.korean + " 스폰알이 없어요!").formatted(Formatting.RED), true);
				return;
			}
			found.decrement(1);
		}
		float yaw = (float) (MathHelper.atan2(enemy.center.getZ() - ground.getZ(), enemy.center.getX() - ground.getX()) * (180.0 / Math.PI)) - 90.0f;
		MobEntity mob = MobSetup.spawn(world, kind, team, ground, yaw);
		if (mob != null) {
			world.spawnParticles(ParticleTypes.POOF, ground.getX() + 0.5, ground.getY() + 1.5, ground.getZ() + 0.5, 20, 0.4, 0.6, 0.4, 0.02);
			world.playSound(null, ground.up(), SoundEvents.ENTITY_EVOKER_CAST_SPELL, SoundCategory.PLAYERS, 1.0f, 1.0f);
			player.sendMessage(Text.literal(kind.korean + " 소환!").formatted(team.formatting), true);
		}
	}

	/** 수비 철골렘: 내 성 안에 소환 */
	public static void spawnGuard(ServerPlayerEntity player, ItemStack egg, MobKind kind, BlockPos ground) {
		GameState gs = GameState.get(server);
		CwTeam team = gs.teamOf(player.getUuid());
		if (team == null) {
			player.sendMessage(Text.literal("팀이 없어요!").formatted(Formatting.RED), true);
			return;
		}
		CastleData home = gs.castle(team);
		if (home == null || !home.insideOuterProtected(ground.up())) {
			player.sendMessage(Text.literal("내 성 안에서만 소환할 수 있어요!").formatted(Formatting.RED), true);
			return;
		}
		ServerWorld world = player.getServerWorld();
		if (!world.getBlockState(ground.up()).getCollisionShape(world, ground.up()).isEmpty()
				|| !world.getBlockState(ground.up(2)).getCollisionShape(world, ground.up(2)).isEmpty()) {
			player.sendMessage(Text.literal("소환할 공간이 없어요!").formatted(Formatting.RED), true);
			return;
		}
		MobEntity mob = MobSetup.spawn(world, kind, team, ground, player.getYaw());
		if (mob == null) return;
		if (!player.isCreative()) egg.decrement(1);
		world.spawnParticles(ParticleTypes.POOF, ground.getX() + 0.5, ground.getY() + 1.5, ground.getZ() + 0.5, 20, 0.6, 1.0, 0.6, 0.02);
		world.playSound(null, ground.up(), SoundEvents.ENTITY_IRON_GOLEM_REPAIR, SoundCategory.PLAYERS, 1.0f, 1.0f);
		player.sendMessage(Text.literal(kind.korean + " 소환! 성을 지켜줄 거예요.").formatted(team.formatting), true);
	}

	// ------------------------------------------------------------------ 상점 NPC

	public static void spawnShop(ServerWorld world, BlockPos pos, float yaw, boolean turretShop) {
		VillagerEntity v = EntityType.VILLAGER.create(world);
		if (v == null) return;
		v.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yaw, 0);
		v.setHeadYaw(yaw);
		v.setBodyYaw(yaw);
		v.setVillagerData(v.getVillagerData().withProfession(turretShop ? VillagerProfession.ARMORER : VillagerProfession.CLERIC).withLevel(5));
		v.addCommandTag(turretShop ? MobSetup.TAG_TURRET_SHOP : MobSetup.TAG_SHOP);
		v.setAiDisabled(true);
		v.setInvulnerable(true);
		v.setPersistent();
		v.setCustomName(turretShop
				? Text.literal("🏹 포탑 상점").formatted(Formatting.AQUA, Formatting.BOLD)
				: Text.literal("💰 상점").formatted(Formatting.GREEN, Formatting.BOLD));
		v.setCustomNameVisible(true);
		world.spawnEntity(v);
	}

	// ------------------------------------------------------------------ 성문 / 코어

	public static void damageGate(ServerWorld world, CwTeam team, int amount) {
		GameState gs = GameState.get(server);
		int hp = gs.gate(team);
		if (hp <= 0 || amount <= 0) return;
		CastleData c = gs.castle(team);
		hp = Math.max(0, hp - amount);
		gs.gateHp.put(team, hp);
		gs.markDirty();
		if (c != null) {
			Vec3d g = c.gateBox().getCenter();
			world.spawnParticles(ParticleTypes.DAMAGE_INDICATOR, g.x, g.y, g.z, 3, 0.5, 1.0, 1.5, 0.1);
			world.playSound(null, BlockPos.ofFloored(g), SoundEvents.ENTITY_ZOMBIE_ATTACK_WOODEN_DOOR, SoundCategory.BLOCKS, 0.8f, 1.0f);
		}
		if (hp == 0) breakGate(world, team);
		updateBars();
	}

	public static void breakGate(ServerWorld world, CwTeam team) {
		GameState gs = GameState.get(server);
		CastleData c = gs.castle(team);
		if (c == null) return;
		BlockPos a = c.gateMin(), b = c.gateMax();
		for (BlockPos p : BlockPos.iterate(a, b)) {
			if (world.getBlockState(p).isOf(CwBlocks.CASTLE_GATE)) {
				world.setBlockState(p, Blocks.AIR.getDefaultState());
			}
		}
		Vec3d g = c.gateBox().getCenter();
		world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, g.x, g.y, g.z, 3, 1, 1, 1, 0);
		world.playSound(null, BlockPos.ofFloored(g), SoundEvents.ENTITY_WITHER_BREAK_BLOCK, SoundCategory.BLOCKS, 3.0f, 0.8f);
		titleAll(Text.literal(team.korean + "팀 성문 파괴!").formatted(team.formatting, Formatting.BOLD),
				Text.literal("이제 몬스터가 플레이어를 노립니다").formatted(Formatting.YELLOW));
		soundAll(SoundEvents.ENTITY_ENDER_DRAGON_GROWL, 0.6f, 1.2f);
	}

	public static void restoreGate(ServerWorld world, CastleData c) {
		for (BlockPos p : BlockPos.iterate(c.gateMin(), c.gateMax())) {
			world.setBlockState(p, CwBlocks.CASTLE_GATE.getDefaultState());
		}
	}

	/** 플레이어가 코어를 때렸을 때 */
	public static void onCoreHit(ServerPlayerEntity player, BlockPos pos) {
		GameState gs = GameState.get(server);
		if (!gs.running) return;
		CwTeam attacker = gs.teamOf(player.getUuid());
		if (attacker == null) return;
		CwTeam target = null;
		for (CastleData c : gs.castles.values()) if (c.insideCore(pos)) target = c.team;
		if (target == null) return;
		if (target == attacker) {
			player.sendMessage(Text.literal("우리 팀 코어예요!").formatted(Formatting.YELLOW), true);
			return;
		}
		if (gs.gate(target) > 0) {
			player.sendMessage(Text.literal("성문이 부서지기 전에는 코어를 공격할 수 없어요!").formatted(Formatting.RED), true);
			return;
		}
		long last = CORE_HIT_COOLDOWN.getOrDefault(player.getUuid(), -100L);
		if (tick - last < 4) return;
		CORE_HIT_COOLDOWN.put(player.getUuid(), tick);
		int dmg = Math.max(1, (int) Math.round(player.getAttributeValue(EntityAttributes.GENERIC_ATTACK_DAMAGE)));
		int hp = Math.max(0, gs.core(target) - dmg);
		gs.coreHp.put(target, hp);
		gs.markDirty();
		ServerWorld world = player.getServerWorld();
		world.spawnParticles(ParticleTypes.CRIT, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 10, 0.4, 0.4, 0.4, 0.2);
		world.playSound(null, pos, SoundEvents.BLOCK_AMETHYST_BLOCK_HIT, SoundCategory.BLOCKS, 1.5f, 0.6f);
		updateBars();
		if (hp == 0) endGame(attacker);
	}

	// ------------------------------------------------------------------ 게임 시작 / 종료

	public static String startGame(ServerPlayerEntity red, ServerPlayerEntity blue) {
		GameState gs = GameState.get(server);
		if (gs.castle(CwTeam.RED) == null || gs.castle(CwTeam.BLUE) == null) return "성이 없어요! 먼저 /cw build 로 성을 지어주세요.";
		ServerWorld world = overworld();
		CwConfig cfg = CwConfig.get();
		clearGameEntities(world);
		gs.players.clear();
		setPlayerTeam(red, CwTeam.RED);
		setPlayerTeam(blue, CwTeam.BLUE);
		for (CwTeam t : CwTeam.values()) {
			gs.gateHp.put(t, cfg.gateHp);
			gs.coreHp.put(t, cfg.coreHp);
			gs.turretLevel.put(t, new int[]{1, 1, 1, 1});
			gs.turretUuid.put(t, new UUID[GameState.TURRET_SLOTS]);
			restoreGate(world, gs.castle(t));
		}
		gs.running = true;
		gs.markDirty();
		server.getGameRules().get(GameRules.DO_MOB_SPAWNING).set(false, server);
		// 눈사람이 비에 녹지 않도록 맑은 날씨로 고정
		server.getGameRules().get(GameRules.DO_WEATHER_CYCLE).set(false, server);
		world.setWeather(24000 * 7, 0, false, false);
		Coins.showSidebar(server.getScoreboard());

		for (ServerPlayerEntity p : new ServerPlayerEntity[]{red, blue}) {
			CwTeam t = gs.teamOf(p.getUuid());
			CastleData c = gs.castle(t);
			BlockPos sp = c.spawnPoint();
			p.teleport(world, sp.getX() + 0.5, sp.getY(), sp.getZ() + 0.5, c.facing > 0 ? -90.0f : 90.0f, 0.0f);
			p.changeGameMode(GameMode.SURVIVAL);
			p.setHealth(p.getMaxHealth());
			p.getHungerManager().setFoodLevel(20);
			Coins.set(p, cfg.startCoins);
			p.giveItemStack(RuleBook.create());
			p.giveItemStack(new ItemStack(CwItems.SHOP_EGG));
			p.giveItemStack(new ItemStack(CwItems.TURRET_SHOP_EGG));
			p.giveItemStack(new ItemStack(Items.STONE_PICKAXE));
			p.setSpawnPoint(World.OVERWORLD, sp, 0.0f, true, false);
		}
		for (CwTeam t : CwTeam.values()) for (int i = 0; i < 4; i++) ensureTurrets(world, gs, t, i);
		updateBars();
		for (int i = 3; i >= 1; i--) {
			int n = i;
			schedule((3 - i) * 20, () -> {
				titleAll(Text.literal(String.valueOf(n)).formatted(Formatting.GOLD, Formatting.BOLD), Text.empty());
				soundAll(SoundEvents.UI_BUTTON_CLICK.value(), 1.0f, 1.0f);
			});
		}
		schedule(60, () -> {
			titleAll(Text.literal("⚔ 성 전쟁 시작! ⚔").formatted(Formatting.GOLD, Formatting.BOLD),
					Text.literal("상대 성의 코어를 먼저 부수면 승리").formatted(Formatting.YELLOW));
			soundAll(SoundEvents.EVENT_RAID_HORN.value(), 1.0f, 1.0f);
		});
		return null;
	}

	public static void endGame(CwTeam winner) {
		GameState gs = GameState.get(server);
		gs.running = false;
		gs.markDirty();
		titleAll(Text.literal("🏆 " + winner.korean + "팀 승리! 🏆").formatted(winner.formatting, Formatting.BOLD),
				Text.literal(winner.opposite().korean + "팀의 코어가 파괴되었습니다").formatted(Formatting.YELLOW));
		soundAll(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
		CastleData c = gs.castle(winner.opposite());
		if (c != null) {
			ServerWorld w = overworld();
			Vec3d v = c.coreVec();
			w.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, v.x, v.y + 1, v.z, 5, 2, 2, 2, 0);
			for (BlockPos p : BlockPos.iterate(c.corePos().add(-1, 0, -1), c.corePos().add(1, 2, 1))) {
				w.setBlockState(p, Blocks.AIR.getDefaultState());
			}
		}
		updateBars();
	}

	public static void stopGame() {
		GameState gs = GameState.get(server);
		gs.running = false;
		gs.markDirty();
		clearGameEntities(overworld());
		for (ServerBossBar bar : BARS.values()) bar.clearPlayers();
	}

	/** 소환된 몬스터와 포탑을 모두 제거 (상점 NPC는 유지) */
	public static void clearGameEntities(ServerWorld world) {
		List<Entity> remove = new ArrayList<>();
		for (Entity e : world.iterateEntities()) {
			if (e.getCommandTags().contains(MobSetup.TAG_MOB) || e.getCommandTags().contains(MobSetup.TAG_RIDER)
					|| e.getCommandTags().contains(MobSetup.TAG_TURRET) || e instanceof com.castlewar.mob.CwFireballEntity) remove.add(e);
		}
		for (Entity e : remove) e.discard();
	}

	// ------------------------------------------------------------------ 포탑

	public static final int TURRET_MAX = 4;
	/** 탑 위에서 스켈레톤이 서는 자리 (탑 중심 기준) */
	private static final int[][] TURRET_OFFSETS = {{0, 0}, {1, -1}, {-1, 1}, {-1, -1}};

	public static int turretCost(int nextLevel) {
		return CwConfig.get().turretPrice(nextLevel);
	}

	public static String buyTurret(ServerPlayerEntity player, int index) {
		GameState gs = GameState.get(server);
		CwTeam team = gs.teamOf(player.getUuid());
		if (team == null) return "팀이 없어요!";
		CastleData c = gs.castle(team);
		if (c == null) return "성이 없어요!";
		int[] lv = gs.turretLevel.get(team);
		if (lv[index] >= TURRET_MAX) return "이미 최대 단계예요!";
		int next = Math.max(2, lv[index] + 1);
		int cost = turretCost(next);
		if (!player.isCreative()) {
			if (!Coins.spend(player, cost)) return "코인이 부족해요! (필요: " + cost + ", 보유: " + Coins.get(player) + ")";
		}
		lv[index] = next;
		gs.markDirty();
		ServerWorld world = overworld();
		ensureTurrets(world, gs, team, index);
		BlockPos top = c.towerTop(index);
		world.spawnParticles(ParticleTypes.TOTEM_OF_UNDYING, top.getX() + 0.5, top.getY() + 1, top.getZ() + 0.5, 30, 1, 1, 1, 0.3);
		world.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 1.0f, 1.0f);
		return null;
	}

	public static void removeItems(ServerPlayerEntity player, net.minecraft.item.Item item, int count) {
		for (int i = 0; i < player.getInventory().size() && count > 0; i++) {
			ItemStack s = player.getInventory().getStack(i);
			if (s.isOf(item)) {
				int take = Math.min(count, s.getCount());
				s.decrement(take);
				count -= take;
			}
		}
	}

	/** 탑 하나의 포탑 스켈레톤 목록 (레벨 수만큼, 없으면 새로 소환) */
	private static List<SkeletonEntity> ensureTurrets(ServerWorld world, GameState gs, CwTeam team, int tower) {
		List<SkeletonEntity> out = new ArrayList<>();
		int level = Math.min(TURRET_MAX, gs.turretLevel.get(team)[tower]);
		CastleData c = gs.castle(team);
		if (c == null) return out;
		UUID[] ids = gs.turretUuid.get(team);
		BlockPos top = c.towerTop(tower);
		for (int k = 0; k < TURRET_MAX; k++) {
			int slot = tower * TURRET_MAX + k;
			SkeletonEntity sk = null;
			if (ids[slot] != null && world.getEntity(ids[slot]) instanceof SkeletonEntity existing && existing.isAlive()) sk = existing;
			if (k >= level) {
				if (sk != null) sk.discard();
				ids[slot] = null;
				continue;
			}
			if (sk == null) {
				if (!world.isChunkLoaded(top.getX() >> 4, top.getZ() >> 4)) continue;
				sk = EntityType.SKELETON.create(world);
				if (sk == null) continue;
				int[] off = TURRET_OFFSETS[k];
				sk.refreshPositionAndAngles(top.getX() + 0.5 + off[0], top.getY(), top.getZ() + 0.5 + off[1], c.facing > 0 ? -90.0f : 90.0f, 0);
				sk.addCommandTag(MobSetup.TAG_TURRET);
				sk.addCommandTag(team.tag());
				sk.setAiDisabled(true);
				sk.setInvulnerable(true);
				sk.setPersistent();
				sk.setCanPickUpLoot(false);
				java.util.Arrays.fill(sk.armorDropChances, 0.0f);
				java.util.Arrays.fill(sk.handDropChances, 0.0f);
				sk.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
				sk.equipStack(EquipmentSlot.HEAD, MobSetup.teamHelmet(team));
				world.spawnEntity(sk);
				ids[slot] = sk.getUuid();
				gs.markDirty();
			}
			sk.setCustomName(Text.literal("🏹 포탑 " + level + "단계").formatted(team.formatting, Formatting.BOLD));
			sk.setCustomNameVisible(k == 0);
			out.add(sk);
		}
		return out;
	}

	private static void tickTurrets(ServerWorld world, GameState gs) {
		int range = CwConfig.get().turretRange;
		float atk = CwConfig.get().turretAtk;
		for (CwTeam team : CwTeam.values()) {
			if (gs.castle(team) == null) continue;
			for (int i = 0; i < 4; i++) {
				for (SkeletonEntity sk : ensureTurrets(world, gs, team, i)) {
					Box box = sk.getBoundingBox().expand(range);
					LivingEntity best = null;
					double bestD = (double) range * range;
					for (LivingEntity e : world.getEntitiesByClass(LivingEntity.class, box, e -> isEnemyOf(team, e, gs))) {
						double d = e.squaredDistanceTo(sk);
						if (d < bestD) {
							bestD = d;
							best = e;
						}
					}
					if (best == null) continue;
					Vec3d from = sk.getEyePos();
					Vec3d to = best.getPos().add(0, best.getHeight() * 0.6, 0);
					float yaw = (float) (MathHelper.atan2(to.z - from.z, to.x - from.x) * (180.0 / Math.PI)) - 90.0f;
					sk.setYaw(yaw);
					sk.setHeadYaw(yaw);
					sk.setBodyYaw(yaw);
					sk.swingHand(net.minecraft.util.Hand.MAIN_HAND);
					CwAttackGoal.trail(world, ParticleTypes.CRIT, from, to);
					world.playSound(null, sk.getBlockPos(), SoundEvents.ENTITY_SKELETON_SHOOT, SoundCategory.HOSTILE, 1.0f, 1.2f);
					best.damage(world.getDamageSources().mobAttack(sk), atk);
				}
			}
		}
	}

	// ------------------------------------------------------------------ 틱

	public static void tick(MinecraftServer s) {
		if (server == null) return;
		tick++;
		if (!SCHEDULED.isEmpty()) {
			List<Scheduled> due = new ArrayList<>();
			for (Iterator<Scheduled> it = SCHEDULED.iterator(); it.hasNext(); ) {
				Scheduled sc = it.next();
				if (sc.at() <= tick) {
					due.add(sc);
					it.remove();
				}
			}
			for (Scheduled sc : due) sc.task().run();
		}
		GameState gs = GameState.get(s);
		ServerWorld world = overworld();
		if (tick % 20 == 0) {
			if (gs.running) tickTurrets(world, gs);
			updateBars();
		}
		if (tick % 10 == 0) tickRiders(world);
	}

	/** (예전 버전의 창 기병) 탈것이 없는 기수는 정리 */
	private static void tickRiders(ServerWorld world) {
		List<Entity> kill = new ArrayList<>();
		for (Entity e : world.iterateEntities()) {
			if (e.getCommandTags().contains(MobSetup.TAG_RIDER)) {
				Entity v = e.getVehicle();
				if (v == null || !v.isAlive()) kill.add(e);
			}
		}
		for (Entity e : kill) e.discard();
	}

	// ------------------------------------------------------------------ 보스바 / 연출

	public static void updateBars() {
		if (server == null) return;
		GameState gs = GameState.get(server);
		CwConfig cfg = CwConfig.get();
		for (CwTeam t : CwTeam.values()) {
			ServerBossBar bar = BARS.computeIfAbsent(t, k -> new ServerBossBar(Text.empty(),
					k == CwTeam.RED ? BossBar.Color.RED : BossBar.Color.BLUE, BossBar.Style.NOTCHED_10));
			if (gs.castle(t) == null || (!gs.running && gs.players.isEmpty())) {
				bar.setVisible(false);
				continue;
			}
			bar.setVisible(true);
			int gate = gs.gate(t), core = gs.core(t);
			if (gate > 0) {
				bar.setName(Text.literal(t.korean + "팀 성문  " + gate + " / " + cfg.gateHp).formatted(t.formatting));
				bar.setPercent(MathHelper.clamp(gate / (float) Math.max(1, cfg.gateHp), 0f, 1f));
			} else {
				bar.setName(Text.literal(t.korean + "팀 코어  " + core + " / " + cfg.coreHp + "  (성문 파괴됨)").formatted(t.formatting, Formatting.BOLD));
				bar.setPercent(MathHelper.clamp(core / (float) Math.max(1, cfg.coreHp), 0f, 1f));
			}
			for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) bar.addPlayer(p);
		}
	}

	public static void titleAll(Text title, Text subtitle) {
		for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
			p.networkHandler.sendPacket(new TitleFadeS2CPacket(5, 40, 10));
			p.networkHandler.sendPacket(new SubtitleS2CPacket(subtitle));
			p.networkHandler.sendPacket(new TitleS2CPacket(title));
		}
	}

	public static void soundAll(SoundEvent sound, float volume, float pitch) {
		for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
			p.playSoundToPlayer(sound, SoundCategory.MASTER, volume, pitch);
		}
	}

	public static boolean isProtected(BlockPos pos, BlockState state) {
		if (server == null) return false;
		if (state.isOf(CwBlocks.ORE_STONE)) return false;
		GameState gs = GameState.get(server);
		for (CastleData c : gs.castles.values()) if (c.insideOuterProtected(pos)) return true;
		return false;
	}
}
