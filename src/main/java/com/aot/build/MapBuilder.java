package com.aot.build;

import com.aot.build.gen.MapPlan;
import com.aot.game.AotState;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/** 맵을 여러 틱에 나눠서 짓는다 (서버가 멈추지 않게 틱당 약 35ms). */
public class MapBuilder {
	private static final long BUDGET_NS = 35_000_000L;
	private static Deque<Runnable> queue;
	private static WorldSink sink;
	private static int total;
	private static int fixIndex = -1;
	private static ServerBossBar bar;
	private static long startMs;

	public static boolean busy() {
		return queue != null;
	}

	public static void start(ServerWorld world, BlockPos center, int radius) {
		MapPlan plan = new MapPlan(radius);
		sink = new WorldSink(world, center);
		List<Runnable> jobs = plan.jobs(sink);
		queue = new ArrayDeque<>(jobs);
		total = jobs.size();
		fixIndex = -1;
		startMs = System.currentTimeMillis();
		bar = new ServerBossBar(Text.literal("월 마리아 건설 중..."), BossBar.Color.GREEN, BossBar.Style.PROGRESS);
		for (ServerPlayerEntity p : world.getServer().getPlayerManager().getPlayerList()) bar.addPlayer(p);

		AotState st = AotState.get(world.getServer());
		st.hasMap = true;
		st.center = center;
		st.radius = radius;
		st.markDirty();
	}

	public static void cancel() {
		queue = null;
		if (bar != null) bar.clearPlayers();
		bar = null;
	}

	public static void tick(MinecraftServer server) {
		if (queue == null) return;
		long t0 = System.nanoTime();
		if (fixIndex < 0) {
			while (!queue.isEmpty() && System.nanoTime() - t0 < BUDGET_NS) queue.poll().run();
			int done = total - queue.size();
			bar.setPercent(Math.min(1f, done / (float) total));
			bar.setName(Text.literal("월 마리아 건설 중... " + (done * 100 / total) + "%"));
			if (queue.isEmpty()) fixIndex = 0;
			return;
		}
		// 마무리: 울타리/판유리/계단 연결 모양
		int step = 4000;
		sink.fixShapes(fixIndex, fixIndex + step);
		fixIndex += step;
		bar.setName(Text.literal("마무리 중..."));
		if (fixIndex >= sink.fix.size()) {
			long sec = (System.currentTimeMillis() - startMs) / 1000;
			server.getPlayerManager().broadcast(Text.literal("월 마리아 완성! (" + sec + "초) /aot tp plaza 로 광장에 갈 수 있어요.").formatted(Formatting.GREEN), false);
			cancel();
		}
	}

	public static void onJoin(ServerPlayerEntity p) {
		if (bar != null) bar.addPlayer(p);
	}
}
