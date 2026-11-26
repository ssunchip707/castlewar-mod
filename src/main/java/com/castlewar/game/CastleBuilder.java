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
				for (int yy = y; yy <= y + CastleData.TOWER_HEIGHT + 6; yy++) {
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

		// 코어 (3x3x3)
		for (int dx = -1; dx <= 1; dx++)
			for (int dz = -1; dz <= 1; dz++)
				for (int dy = 0; dy <= 2; dy++)
					set(world, m.set(o.getX() + dx, o.getY() + dy, o.getZ() + dz), CwBlocks.CASTLE_CORE.getDefaultState());
		// 코어 주변 장식
		for (int dx = -2; dx <= 2; dx++)
			for (int dz = -2; dz <= 2; dz++)
				if (Math.abs(dx) == 2 || Math.abs(dz) == 2) set(world, m.set(o.getX() + dx, o.getY() - 1, o.getZ() + dz), trim);

		// 특수 돌 (성 뒤쪽 양옆에 3x3 두 덩어리)
		int back = -c.facing * 12;
		for (int side : new int[]{-11, 11}) {
			for (int dx = -1; dx <= 1; dx++)
				for (int dz = -1; dz <= 1; dz++)
					set(world, m.set(o.getX() + back + dx, o.getY(), o.getZ() + side + dz), CwBlocks.ORE_STONE.getDefaultState());
		}
	}
}
