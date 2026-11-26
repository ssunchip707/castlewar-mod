package com.castlewar.game;

import com.castlewar.registry.CwBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

/**
 * /cw build : 플레이어 위치를 중심으로 X축 방향에 성 두 개를 짓는다.
 * 성벽 사이 간격은 설정값 castleGap (기본 150블럭).
 */
public class CastleBuilder {
	private static final int FLAGS = Block.NOTIFY_LISTENERS | Block.FORCE_STATE | Block.SKIP_DROPS;

	public static void buildArena(ServerWorld world, BlockPos origin) {
		int gap = CwConfig.get().castleGap;
		int offset = gap / 2 + CastleData.HALF;
		int y = origin.getY();
		BlockPos redCenter = new BlockPos(origin.getX() - offset, y, origin.getZ());
		BlockPos blueCenter = new BlockPos(origin.getX() + offset, y, origin.getZ());

		// 경기장 평탄화: 잔디 바닥 + 위쪽 공기
		int minX = redCenter.getX() - CastleData.ZONE - 2, maxX = blueCenter.getX() + CastleData.ZONE + 2;
		int minZ = origin.getZ() - CastleData.ZONE - 2, maxZ = origin.getZ() + CastleData.ZONE + 2;
		BlockPos.Mutable m = new BlockPos.Mutable();
		BlockState grass = Blocks.GRASS_BLOCK.getDefaultState();
		BlockState dirt = Blocks.DIRT.getDefaultState();
		BlockState air = Blocks.AIR.getDefaultState();
		for (int x = minX; x <= maxX; x++) {
			for (int z = minZ; z <= maxZ; z++) {
				set(world, m.set(x, y - 2, z), dirt);
				set(world, m.set(x, y - 1, z), grass);
				for (int yy = y; yy <= y + CastleData.KEEP_ROOF + 10; yy++) {
					m.set(x, yy, z);
					if (!world.getBlockState(m).isAir()) world.setBlockState(m, air, FLAGS);
				}
			}
		}
		// 두 성 사이 길
		BlockState path = Blocks.DIRT_PATH.getDefaultState();
		for (int x = redCenter.getX() + CastleData.HALF; x <= blueCenter.getX() - CastleData.HALF; x++) {
			for (int z = -2; z <= 2; z++) set(world, m.set(x, y - 1, origin.getZ() + z), path);
		}

		CastleData red = new CastleData(CwTeam.RED, redCenter, 1);
		CastleData blue = new CastleData(CwTeam.BLUE, blueCenter, -1);
		buildCastle(world, red);
		buildCastle(world, blue);

		GameState gs = GameState.get(world.getServer());
		gs.castles.put(CwTeam.RED, red);
		gs.castles.put(CwTeam.BLUE, blue);
		CwConfig cfg = CwConfig.get();
		for (CwTeam t : CwTeam.values()) {
			gs.gateHp.put(t, cfg.gateHp);
			gs.coreHp.put(t, cfg.coreHp);
		}
		gs.markDirty();
	}

	private static void set(ServerWorld world, BlockPos pos, BlockState state) {
		world.setBlockState(pos, state, FLAGS);
	}

	public static void buildCastle(ServerWorld world, CastleData c) {
		BlockPos o = c.center;
		int H = CastleData.HALF;
		BlockState wall = Blocks.STONE_BRICKS.getDefaultState();
		BlockState floor = Blocks.POLISHED_ANDESITE.getDefaultState();
		BlockState trim = (c.team == CwTeam.RED ? Blocks.RED_CONCRETE : Blocks.BLUE_CONCRETE).getDefaultState();
		BlockState wool = (c.team == CwTeam.RED ? Blocks.RED_WOOL : Blocks.BLUE_WOOL).getDefaultState();
		BlockPos.Mutable m = new BlockPos.Mutable();

		// 바닥
		for (int dx = -H; dx <= H; dx++)
			for (int dz = -H; dz <= H; dz++)
				set(world, m.set(o.getX() + dx, o.getY() - 1, o.getZ() + dz), floor);

		// 성벽 + 성가퀴
		for (int dx = -H; dx <= H; dx++) {
			for (int dz = -H; dz <= H; dz++) {
				if (Math.abs(dx) != H && Math.abs(dz) != H) continue;
				for (int dy = 0; dy < CastleData.WALL_HEIGHT; dy++) {
					set(world, m.set(o.getX() + dx, o.getY() + dy, o.getZ() + dz), dy == CastleData.WALL_HEIGHT - 1 ? trim : wall);
				}
				if (((dx + dz) & 1) == 0) set(world, m.set(o.getX() + dx, o.getY() + CastleData.WALL_HEIGHT, o.getZ() + dz), wall);
			}
		}

		// 꼭짓점 탑 4개
		int T = CastleData.TOWER_HALF;
		for (int i = 0; i < 4; i++) {
			BlockPos top = c.towerTop(i);
			for (int dx = -T; dx <= T; dx++) {
				for (int dz = -T; dz <= T; dz++) {
					for (int dy = 0; dy < CastleData.TOWER_HEIGHT; dy++) {
						BlockState s = dy == CastleData.TOWER_HEIGHT - 1 ? trim : wall;
						set(world, m.set(top.getX() + dx, o.getY() + dy, top.getZ() + dz), s);
					}
					boolean edge = Math.abs(dx) == T || Math.abs(dz) == T;
					if (edge && ((dx + dz) & 1) == 0) set(world, m.set(top.getX() + dx, top.getY(), top.getZ() + dz), wall);
				}
			}
			// 깃발 대신 양털 기둥
			set(world, m.set(top.getX() + T, top.getY() + 1, top.getZ() + T), wool);
			set(world, m.set(top.getX() - T, top.getY() + 1, top.getZ() - T), wool);
		}

		// 성문
		for (BlockPos p : BlockPos.iterate(c.gateMin(), c.gateMax())) set(world, p, CwBlocks.CASTLE_GATE.getDefaultState());

		buildKeep(world, c, wall, trim);
	}

	/**
	 * 중앙 타워: 7x7, 안쪽 5x5 둘레를 따라 올라가는 나선 계단 (15칸),
	 * 가운데는 3x3 기둥, 지붕 위에 코어 3x3x3.
	 * 입구는 성문 쪽 벽.
	 */
	private static void buildKeep(ServerWorld world, CastleData c, BlockState wall, BlockState trim) {
		BlockPos o = c.center;
		int K = CastleData.KEEP_HALF;
		int R = CastleData.KEEP_ROOF;
		int f = c.facing;
		BlockPos.Mutable m = new BlockPos.Mutable();
		BlockState air = Blocks.AIR.getDefaultState();
		BlockState light = Blocks.SEA_LANTERN.getDefaultState();

		// 바깥 벽 + 내부 비우기
		for (int dx = -K; dx <= K; dx++) {
			for (int dz = -K; dz <= K; dz++) {
				boolean edge = Math.abs(dx) == K || Math.abs(dz) == K;
				for (int dy = 0; dy < R; dy++) {
					set(world, m.set(o.getX() + dx, o.getY() + dy, o.getZ() + dz), edge ? (dy == R - 1 ? trim : wall) : air);
				}
			}
		}
		// 가운데 3x3 기둥 (조명 포함)
		for (int dx = -1; dx <= 1; dx++)
			for (int dz = -1; dz <= 1; dz++)
				for (int dy = 0; dy < R; dy++) {
					boolean lamp = (dx == 0 || dz == 0) && !(dx == 0 && dz == 0) && dy % 5 == 2;
					set(world, m.set(o.getX() + dx, o.getY() + dy, o.getZ() + dz), lamp ? light : wall);
				}

		// 안쪽 5x5 둘레 칸 순서 (입구 칸부터 한 바퀴)
		java.util.List<int[]> ring = new java.util.ArrayList<>();
		int[][] corners = {{2, 0}, {2, 2}, {-2, 2}, {-2, -2}, {2, -2}, {2, 0}};
		int[] cur = {2, 0};
		ring.add(new int[]{2, 0});
		for (int ci = 1; ci < corners.length; ci++) {
			int[] t = corners[ci];
			while (cur[0] != t[0] || cur[1] != t[1]) {
				cur = new int[]{cur[0] + Integer.signum(t[0] - cur[0]), cur[1] + Integer.signum(t[1] - cur[1])};
				if (cur[0] == 2 && cur[1] == 0) break;
				ring.add(cur);
			}
		}
		// ring: 16칸, 0번이 입구 칸. 성문 방향(f)으로 x 를 뒤집는다.
		// 1..15번 칸에 계단 (k = 0..14), 계단 아래는 벽돌로 채움
		for (int i = 1; i < ring.size(); i++) {
			int k = i - 1;
			int[] p = ring.get(i);
			int[] next = ring.get((i + 1) % ring.size());
			int x = o.getX() + p[0] * f, z = o.getZ() + p[1];
			for (int dy = 0; dy < k; dy++) set(world, m.set(x, o.getY() + dy, z), wall);
			int ddx = (next[0] - p[0]) * f, ddz = next[1] - p[1];
			net.minecraft.util.math.Direction dir = net.minecraft.util.math.Direction.fromVector(ddx, 0, ddz);
			if (dir == null || i == ring.size() - 1) dir = net.minecraft.util.math.Direction.fromVector(Integer.signum(ddx), 0, Integer.signum(ddz));
			if (dir == null) dir = net.minecraft.util.math.Direction.NORTH;
			set(world, m.set(x, o.getY() + k, z), Blocks.STONE_BRICK_STAIRS.getDefaultState()
					.with(net.minecraft.block.StairsBlock.FACING, dir));
		}

		// 지붕 (마지막 계단 두 칸 위는 구멍)
		java.util.Set<Long> holes = new java.util.HashSet<>();
		for (int i = ring.size() - 2; i < ring.size(); i++) {
			int[] p = ring.get(i);
			holes.add(BlockPos.asLong(o.getX() + p[0] * f, 0, o.getZ() + p[1]));
		}
		for (int dx = -K; dx <= K; dx++) {
			for (int dz = -K; dz <= K; dz++) {
				int x = o.getX() + dx, z = o.getZ() + dz;
				if (!holes.contains(BlockPos.asLong(x, 0, z))) set(world, m.set(x, o.getY() + R, z), trim);
				boolean edge = Math.abs(dx) == K || Math.abs(dz) == K;
				if (edge && ((dx + dz) & 1) == 0) set(world, m.set(x, o.getY() + R + 1, z), wall);
			}
		}

		// 입구 (성문 쪽 벽, 2칸 높이)
		for (int dy = 0; dy < 2; dy++) set(world, m.set(o.getX() + K * f, o.getY() + dy, o.getZ()), air);

		// 코어 3x3x3 (지붕 위)
		BlockPos core = c.corePos();
		for (int dx = -1; dx <= 1; dx++)
			for (int dz = -1; dz <= 1; dz++)
				for (int dy = 0; dy <= 2; dy++)
					set(world, m.set(core.getX() + dx, core.getY() + dy, core.getZ() + dz), CwBlocks.CASTLE_CORE.getDefaultState());
	}
}
