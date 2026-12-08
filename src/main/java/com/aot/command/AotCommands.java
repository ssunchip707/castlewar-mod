package com.aot.command;

import com.aot.build.MapBuilder;
import com.aot.entity.TitanKind;
import com.aot.game.AotSettings;
import com.aot.game.AotState;
import com.aot.game.WaveManager;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.command.CommandSource;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.Arrays;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

public class AotCommands {
	public static void register(CommandDispatcher<ServerCommandSource> d) {
		LiteralArgumentBuilder<ServerCommandSource> root = literal("aot").requires(s -> s.hasPermissionLevel(2));

		root.then(literal("build")
				.executes(ctx -> build(ctx, 110))
				.then(argument("radius", IntegerArgumentType.integer(60, 200)).executes(ctx -> build(ctx, IntegerArgumentType.getInteger(ctx, "radius")))));

		root.then(literal("cancelbuild").executes(ctx -> {
			MapBuilder.cancel();
			ok(ctx.getSource(), "건설을 멈췄어요. (이미 놓인 블럭은 그대로)");
			return 1;
		}));

		root.then(literal("start")
				.executes(ctx -> start(ctx, 1, 1))
				.then(argument("stage", IntegerArgumentType.integer(1))
						.executes(ctx -> start(ctx, IntegerArgumentType.getInteger(ctx, "stage"), 1))
						.then(argument("wave", IntegerArgumentType.integer(1))
								.executes(ctx -> start(ctx, IntegerArgumentType.getInteger(ctx, "stage"), IntegerArgumentType.getInteger(ctx, "wave"))))));

		root.then(literal("stop").executes(ctx -> {
			WaveManager.stop(ctx.getSource().getServer(), true);
			ok(ctx.getSource(), "웨이브를 멈추고 거인을 모두 없앴어요.");
			return 1;
		}));

		root.then(literal("skip").executes(ctx -> {
			if (!WaveManager.running()) return fail(ctx.getSource(), "진행 중인 웨이브가 없어요.");
			WaveManager.skip(ctx.getSource().getServer());
			ok(ctx.getSource(), "이번 웨이브를 건너뛰었어요.");
			return 1;
		}));

		root.then(literal("status").executes(ctx -> {
			ok(ctx.getSource(), WaveManager.status());
			return 1;
		}));

		root.then(literal("killall").executes(ctx -> {
			int n = WaveManager.killAll(ctx.getSource().getServer());
			ok(ctx.getSource(), "거인 " + n + "마리를 없앴어요.");
			return 1;
		}));

		root.then(literal("reload").executes(ctx -> {
			String err = AotSettings.load();
			if (err != null) return fail(ctx.getSource(), "config/aot.json 읽기 실패: " + err);
			ok(ctx.getSource(), "config/aot.json 을 다시 읽었어요. 스테이지 " + AotSettings.get().stages.size() + "개");
			return 1;
		}));

		root.then(literal("resetconfig").executes(ctx -> {
			AotSettings.resetToDefaults();
			ok(ctx.getSource(), "설정과 스테이지 구성을 기본값으로 되돌렸어요.");
			return 1;
		}));

		root.then(literal("spawn").then(argument("titan", StringArgumentType.word())
				.suggests((c, b) -> CommandSource.suggestMatching(Arrays.stream(TitanKind.values()).map(k -> k.id), b))
				.executes(ctx -> spawn(ctx, 1))
				.then(argument("count", IntegerArgumentType.integer(1, 50)).executes(ctx -> spawn(ctx, IntegerArgumentType.getInteger(ctx, "count"))))));

		for (String place : new String[]{"plaza", "gate", "wall", "forest"}) {
			root.then(literal("tp").then(literal(place).executes(ctx -> tp(ctx, place))));
		}

		d.register(root);
	}

	private static int build(CommandContext<ServerCommandSource> ctx, int radius) {
		ServerCommandSource src = ctx.getSource();
		if (MapBuilder.busy()) return fail(src, "이미 짓는 중이에요. 멈추려면 /aot cancelbuild");
		BlockPos center = BlockPos.ofFloored(src.getPosition());
		MapBuilder.start(src.getWorld(), center, radius);
		int size = (radius + 130) * 2;
		ok(src, "여기를 중심으로 월 마리아를 짓기 시작했어요. (성벽 반지름 " + radius + ", 맵 " + size + "x" + size + ")");
		ok(src, "몇 분 걸려요. 평평한 월드(슈퍼플랫)에서 하는 걸 추천해요. 위쪽 진행바로 확인하세요.");
		return 1;
	}

	private static int start(CommandContext<ServerCommandSource> ctx, int stage, int wave) {
		String err = WaveManager.start(ctx.getSource().getServer(), stage, wave);
		if (err != null) return fail(ctx.getSource(), err);
		if (!AotState.get(ctx.getSource().getServer()).hasMap)
			ok(ctx.getSource(), "맵이 아직 없어서 플레이어 주변에 거인이 나와요. (/aot build 로 맵을 먼저 지을 수 있어요)");
		return 1;
	}

	private static int spawn(CommandContext<ServerCommandSource> ctx, int count) throws CommandSyntaxException {
		String id = StringArgumentType.getString(ctx, "titan");
		TitanKind k = TitanKind.byId(id);
		if (k == null) return fail(ctx.getSource(), "모르는 거인: " + id);
		ServerWorld w = ctx.getSource().getWorld();
		Vec3d base = ctx.getSource().getPosition();
		Vec3d look = ctx.getSource().getEntity() != null ? ctx.getSource().getEntity().getRotationVector().multiply(1, 0, 1).normalize() : new Vec3d(0, 0, 1);
		for (int i = 0; i < count; i++) {
			Vec3d p = base.add(look.multiply(6 + k.width * 1.5 + i * (k.width + 1)));
			WaveManager.spawn(w, k, p);
		}
		ok(ctx.getSource(), k.korean + " " + count + "마리 소환");
		return 1;
	}

	private static int tp(CommandContext<ServerCommandSource> ctx, String place) throws CommandSyntaxException {
		ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
		AotState st = AotState.get(ctx.getSource().getServer());
		if (!st.hasMap) return fail(ctx.getSource(), "맵이 없어요. /aot build 로 먼저 지어주세요.");
		BlockPos c = st.center;
		int R = st.radius;
		double x = c.getX() + 0.5, y = c.getY(), z = c.getZ() + 0.5;
		float yaw = 0;
		switch (place) {
			case "plaza" -> { z += 8; yaw = 180; }
			case "gate" -> { z += R + 24; yaw = 180; }
			case "wall" -> { y += 40; x += R - 1; yaw = 90; }
			default -> { z += R + 80; yaw = 180; }
		}
		p.teleport(ctx.getSource().getServer().getOverworld(), x, y, z, yaw, 0);
		return 1;
	}

	private static void ok(ServerCommandSource src, String msg) {
		src.sendFeedback(() -> Text.literal(msg).formatted(Formatting.GREEN), false);
	}

	private static int fail(ServerCommandSource src, String msg) {
		src.sendError(Text.literal(msg));
		return 0;
	}
}
