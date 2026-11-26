package com.castlewar.game;

import com.castlewar.registry.CwBlocks;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.FenceBlock;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.LanternBlock;
import net.minecraft.block.PaneBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.WallBlock;
import net.minecraft.block.enums.BedPart;
import net.minecraft.block.enums.BlockHalf;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.Direction;

import java.util.ArrayList;
import java.util.List;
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

	/** 성 로컬 좌표 도우미: +x 가 성문(상대 성) 방향. facing 에 따라 x 를 뒤집는다. */
	private static class L {
		final ServerWorld w;
		final BlockPos o;
		final int f;
		final List<BlockPos> connect = new ArrayList<>();
		final BlockPos.Mutable m = new BlockPos.Mutable();

		L(ServerWorld w, CastleData c) {
			this.w = w;
			this.o = c.center;
			this.f = c.facing;
		}

		BlockPos pos(int x, int y, int z) {
			return new BlockPos(o.getX() + x * f, o.getY() + y, o.getZ() + z);
		}

		Direction d(Direction local) {
			return (f < 0 && local.getAxis() == Direction.Axis.X) ? local.getOpposite() : local;
		}

		void set(int x, int y, int z, BlockState s) {
			w.setBlockState(m.set(o.getX() + x * f, o.getY() + y, o.getZ() + z), s, FLAGS);
			Block b = s.getBlock();
			if (b instanceof FenceBlock || b instanceof PaneBlock || b instanceof WallBlock) connect.add(pos(x, y, z));
		}

		void set(int x, int y, int z, Block b) {
			set(x, y, z, b.getDefaultState());
		}

		void fill(int x1, int y1, int z1, int x2, int y2, int z2, BlockState s) {
			for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++)
				for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++)
					for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++)
						set(x, y, z, s);
		}

		void fill(int x1, int y1, int z1, int x2, int y2, int z2, Block b) {
			fill(x1, y1, z1, x2, y2, z2, b.getDefaultState());
		}

		BlockState facing(Block b, Direction local) {
			return b.getDefaultState().with(Properties.HORIZONTAL_FACING, d(local));
		}

		BlockState stair(Block b, Direction local) {
			return b.getDefaultState().with(StairsBlock.FACING, d(local));
		}

		/** 울타리/판유리/담장 연결 모양 다시 계산 */
		void finish() {
			for (BlockPos p : connect) {
				BlockState s = w.getBlockState(p);
				w.setBlockState(p, Block.postProcessState(s, w, p), FLAGS);
			}
		}
	}

	/** 위치마다 고정된 0..99 난수 (성 로컬 좌표 기준, 다시 지어도 같은 무늬) */
	public static int hash(int x, int y, int z) {
		long h = x * 92821L + y * 68917L + z * 31337L;
		h = (h * h + h * 7L) % 1000003L;
		if (h < 0) h += 1000003L;
		return (int) (h % 100);
	}

	/** 성벽 질감: 아래 2줄은 조약돌 받침, 위는 금 간/이끼 낀 석재 벽돌 섞기 */
	public static BlockState wallAt(int x, int y, int z) {
		int r = hash(x, y, z);
		if (y <= 1) {
			if (r < 50) return Blocks.COBBLESTONE.getDefaultState();
			if (r < 70) return Blocks.ANDESITE.getDefaultState();
			if (r < 85) return Blocks.MOSSY_COBBLESTONE.getDefaultState();
			return Blocks.STONE_BRICKS.getDefaultState();
		}
		if (r < 58) return Blocks.STONE_BRICKS.getDefaultState();
		if (r < 74) return Blocks.CRACKED_STONE_BRICKS.getDefaultState();
		if (r < 88) return Blocks.MOSSY_STONE_BRICKS.getDefaultState();
		if (r < 95) return Blocks.STONE.getDefaultState();
		return Blocks.ANDESITE.getDefaultState();
	}

	/** 바닥 질감: 안산암/조약돌/자갈/석재 벽돌 섞기 */
	public static BlockState floorAt(int x, int y, int z) {
		int r = hash(x, y, z);
		if (r < 35) return Blocks.POLISHED_ANDESITE.getDefaultState();
		if (r < 55) return Blocks.ANDESITE.getDefaultState();
		if (r < 70) return Blocks.COBBLESTONE.getDefaultState();
		if (r < 80) return Blocks.STONE_BRICKS.getDefaultState();
		if (r < 88) return Blocks.GRAVEL.getDefaultState();
		if (r < 95) return Blocks.STONE.getDefaultState();
		return Blocks.MOSSY_COBBLESTONE.getDefaultState();
	}

	public static void buildCastle(ServerWorld world, CastleData c) {
		L l = new L(world, c);
		int H = CastleData.HALF;
		BlockState wall = Blocks.STONE_BRICKS.getDefaultState();
		BlockState floor = Blocks.POLISHED_ANDESITE.getDefaultState();
		BlockState trim = (c.team == CwTeam.RED ? Blocks.RED_CONCRETE : Blocks.BLUE_CONCRETE).getDefaultState();
		BlockState wool = (c.team == CwTeam.RED ? Blocks.RED_WOOL : Blocks.BLUE_WOOL).getDefaultState();

		// 바닥
		for (int x = -H; x <= H; x++)
			for (int z = -H; z <= H; z++) l.set(x, -1, z, floorAt(x, -1, z));

		// 성벽 + 성가퀴
		for (int dx = -H; dx <= H; dx++) {
			for (int dz = -H; dz <= H; dz++) {
				if (Math.abs(dx) != H && Math.abs(dz) != H) continue;
				for (int dy = 0; dy < CastleData.WALL_HEIGHT; dy++) l.set(dx, dy, dz, dy == CastleData.WALL_HEIGHT - 1 ? trim : wallAt(dx, dy, dz));
				if (((dx + dz) & 1) == 0) l.set(dx, CastleData.WALL_HEIGHT, dz, wallAt(dx, CastleData.WALL_HEIGHT, dz));
			}
		}

		// 꼭짓점 탑 4개
		int T = CastleData.TOWER_HALF;
		for (int sx = -1; sx <= 1; sx += 2) {
			for (int sz = -1; sz <= 1; sz += 2) {
				int tx = sx * H, tz = sz * H;
				for (int dx = -T; dx <= T; dx++) {
					for (int dz = -T; dz <= T; dz++) {
						for (int dy = 0; dy < CastleData.TOWER_HEIGHT; dy++)
							l.set(tx + dx, dy, tz + dz, dy == CastleData.TOWER_HEIGHT - 1 ? trim : wallAt(tx + dx, dy, tz + dz));
						boolean edge = Math.abs(dx) == T || Math.abs(dz) == T;
						if (edge && ((dx + dz) & 1) == 0) l.set(tx + dx, CastleData.TOWER_HEIGHT, tz + dz, wallAt(tx + dx, CastleData.TOWER_HEIGHT, tz + dz));
					}
				}
				// 깃발: 울타리 기둥 + 양털
				l.set(tx + T, CastleData.TOWER_HEIGHT + 1, tz + T, Blocks.OAK_FENCE);
				l.set(tx + T, CastleData.TOWER_HEIGHT + 2, tz + T, Blocks.OAK_FENCE);
				l.set(tx + T, CastleData.TOWER_HEIGHT + 3, tz + T, wool);
			}
		}

		// 성문 + 성문 위 아치 장식
		for (int dz = -CastleData.GATE_HALF_WIDTH; dz <= CastleData.GATE_HALF_WIDTH; dz++)
			for (int dy = 0; dy < CastleData.GATE_HEIGHT; dy++)
				l.set(H, dy, dz, CwBlocks.CASTLE_GATE);
		l.fill(H + 1, CastleData.GATE_HEIGHT, -3, H + 1, CastleData.GATE_HEIGHT, 3, Blocks.CHISELED_STONE_BRICKS);
		l.set(H + 1, CastleData.GATE_HEIGHT - 1, -3, l.stair(Blocks.STONE_BRICK_STAIRS, Direction.WEST).with(StairsBlock.HALF, BlockHalf.TOP));
		l.set(H + 1, CastleData.GATE_HEIGHT - 1, 3, l.stair(Blocks.STONE_BRICK_STAIRS, Direction.WEST).with(StairsBlock.HALF, BlockHalf.TOP));
		l.set(H + 1, CastleData.GATE_HEIGHT + 1, 0, wool);

		buildKeep(l, wall, trim);
		buildYard(l, c, wool);
		l.finish();
	}

	/**
	 * 중앙 타워: 11x11, 앞뒤로 뚫린 1층 통로(3칸 폭),
	 * 안쪽 둘레(폭 3칸)를 따라 한 바퀴 도는 공중 나선 계단, 지붕 위에 코어 3x3x3.
	 */
	private static void buildKeep(L l, BlockState wall, BlockState trim) {
		int K = CastleData.KEEP_HALF;
		int R = CastleData.KEEP_ROOF;
		int N = CastleData.KEEP_STEPS;
		BlockState air = Blocks.AIR.getDefaultState();

		// 바깥 벽 + 내부 비우기
		for (int dx = -K; dx <= K; dx++)
			for (int dz = -K; dz <= K; dz++) {
				boolean edge = Math.abs(dx) == K || Math.abs(dz) == K;
				for (int dy = 0; dy < R; dy++) l.set(dx, dy, dz, edge ? (dy == R - 1 ? trim : wallAt(dx, dy, dz)) : air);
			}
		// 가운데 3x3 기둥 (바다 랜턴 조명)
		for (int dx = -1; dx <= 1; dx++)
			for (int dz = -1; dz <= 1; dz++)
				for (int dy = 0; dy < R; dy++) {
					boolean lamp = (dx == 0 || dz == 0) && !(dx == 0 && dz == 0) && dy % 4 == 2;
					l.set(dx, dy, dz, lamp ? Blocks.SEA_LANTERN.getDefaultState() : wall);
				}
		// 나선 계단: 각도에 따라 0..N-1 번 칸, 0번(성문 쪽)은 입구 바닥
		for (int dx = -K + 1; dx <= K - 1; dx++)
			for (int dz = -K + 1; dz <= K - 1; dz++) {
				int idx = stepIndex(dx, dz);
				if (idx <= 0) continue;
				int k = idx - 1;
				double ang = Math.atan2(dz, dx);
				double tx = -Math.sin(ang), tz = Math.cos(ang);
				Direction dir = Math.abs(tx) > Math.abs(tz) ? (tx > 0 ? Direction.EAST : Direction.WEST) : (tz > 0 ? Direction.SOUTH : Direction.NORTH);
				l.set(dx, k, dz, l.stair(Blocks.STONE_BRICK_STAIRS, dir));
			}
		// 지붕 (마지막 계단 세 칸 위는 구멍) + 성가퀴
		for (int dx = -K; dx <= K; dx++)
			for (int dz = -K; dz <= K; dz++) {
				boolean edge = Math.abs(dx) == K || Math.abs(dz) == K;
				int idx = edge ? -1 : stepIndex(dx, dz);
				if (idx < N - 3) l.set(dx, R, dz, trim);
				if (edge && ((dx + dz) & 1) == 0) l.set(dx, R + 1, dz, wallAt(dx, R + 1, dz));
			}
		// 1층 통로: 앞(성문 쪽)과 뒤에 3칸 폭, 3칸 높이 입구
		for (int s = -1; s <= 1; s += 2)
			l.fill(s * K, 0, -1, s * K, 2, 1, air);
		// 창문 (화살 구멍)
		for (int y : new int[]{6, 12, 17})
			for (int o : new int[]{-3, 3}) {
				l.set(K, y, o, air);
				l.set(-K, y, o, air);
				l.set(o, y, K, air);
				l.set(o, y, -K, air);
			}
		// 코어 3x3x3 (지붕 위)
		l.fill(-1, R + 1, -1, 1, R + 3, 1, CwBlocks.CASTLE_CORE);
	}

	/** 나선 계단 칸 번호 (기둥/벽이면 -1). 성문 쪽(+x)이 0번, +z 쪽으로 돌며 증가 */
	public static int stepIndex(int dx, int dz) {
		int r = Math.max(Math.abs(dx), Math.abs(dz));
		if (r < 2 || r > CastleData.KEEP_HALF - 1) return -1;
		double ang = Math.atan2(dz, dx);
		if (ang < 0) ang += Math.PI * 2;
		int n = CastleData.KEEP_STEPS;
		return (int) Math.floor(ang / (Math.PI * 2) * n + 0.5) % n;
	}

	/** 성 안마당 구조물: 길, 가로등, 병영, 대장간, 마구간, 우물, 횃불 */
	private static void buildYard(L l, CastleData c, BlockState wool) {
		int H = CastleData.HALF;
		Block bed = c.team == CwTeam.RED ? Blocks.RED_BED : Blocks.BLUE_BED;

		// 성문 → 중앙 타워 길 + 가로등
		l.fill(CastleData.KEEP_HALF + 1, -1, -1, H - 1, -1, 1, Blocks.STONE_BRICKS);
		l.fill(-H + 1, -1, -1, -CastleData.KEEP_HALF - 1, -1, 1, Blocks.STONE_BRICKS);
		for (int x : new int[]{8, 13, 18, -9, -15}) {
			for (int z : new int[]{-3, 3}) {
				l.set(x, 0, z, Blocks.OAK_FENCE);
				l.set(x, 1, z, Blocks.OAK_FENCE);
				l.set(x, 2, z, Blocks.LANTERN);
			}
		}

		// ---- 병영 (앞 왼쪽) x 8..16, z -16..-10
		l.fill(8, -1, -16, 16, -1, -10, Blocks.OAK_PLANKS);
		l.fill(8, 0, -16, 16, 3, -10, Blocks.OAK_PLANKS);
		l.fill(9, 0, -15, 15, 3, -11, Blocks.AIR);
		for (int x : new int[]{8, 16}) for (int z : new int[]{-16, -10}) l.fill(x, 0, z, x, 3, z, Blocks.OAK_LOG);
		l.set(12, 0, -10, Blocks.AIR);
		l.set(12, 1, -10, Blocks.AIR);
		for (int x : new int[]{10, 14}) {
			l.set(x, 1, -16, Blocks.GLASS_PANE);
			l.set(x, 1, -10, Blocks.GLASS_PANE);
		}
		l.set(8, 1, -13, Blocks.GLASS_PANE);
		l.set(16, 1, -13, Blocks.GLASS_PANE);
		// 지붕 (박공)
		for (int i = 0; i <= 3; i++) {
			l.fill(7, 4 + i, -17 + i, 17, 4 + i, -17 + i, l.stair(Blocks.SPRUCE_STAIRS, Direction.SOUTH));
			l.fill(7, 4 + i, -9 - i, 17, 4 + i, -9 - i, l.stair(Blocks.SPRUCE_STAIRS, Direction.NORTH));
			if (i > 0) {
				l.fill(8, 4 + i - 1, -16 + i, 8, 4 + i - 1, -10 - i, Blocks.OAK_PLANKS);
				l.fill(16, 4 + i - 1, -16 + i, 16, 4 + i - 1, -10 - i, Blocks.OAK_PLANKS);
			}
		}
		l.fill(7, 7, -13, 17, 7, -13, Blocks.SPRUCE_SLAB);
		l.fill(8, 6, -13, 8, 6, -13, Blocks.OAK_PLANKS);
		l.fill(16, 6, -13, 16, 6, -13, Blocks.OAK_PLANKS);
		// 침대 3개 + 상자
		for (int x : new int[]{10, 12, 14}) {
			BlockState foot = bed.getDefaultState().with(HorizontalFacingBlock.FACING, Direction.NORTH).with(BedBlock.PART, BedPart.FOOT);
			BlockState head = bed.getDefaultState().with(HorizontalFacingBlock.FACING, Direction.NORTH).with(BedBlock.PART, BedPart.HEAD);
			l.set(x, 0, -14, foot);
			l.set(x, 0, -15, head);
		}
		l.set(9, 0, -11, Blocks.BARREL);
		l.set(15, 0, -11, Blocks.CRAFTING_TABLE);
		l.set(9, 2, -15, l.facing(Blocks.WALL_TORCH, Direction.SOUTH));
		l.set(15, 2, -15, l.facing(Blocks.WALL_TORCH, Direction.SOUTH));

		// ---- 대장간 (앞 오른쪽) x 8..15, z 10..15
		l.fill(8, -1, 10, 15, -1, 15, Blocks.COBBLESTONE);
		for (int x : new int[]{8, 15}) for (int z : new int[]{10, 15}) l.fill(x, 0, z, x, 3, z, Blocks.SPRUCE_LOG);
		l.fill(7, 4, 9, 16, 4, 16, Blocks.DARK_OAK_SLAB);
		l.fill(9, 0, 15, 14, 2, 15, Blocks.COBBLESTONE);
		l.set(10, 0, 14, l.facing(Blocks.FURNACE, Direction.NORTH));
		l.set(11, 0, 14, l.facing(Blocks.BLAST_FURNACE, Direction.NORTH));
		l.set(12, 0, 14, Blocks.SMITHING_TABLE);
		l.set(13, 0, 14, Blocks.LAVA_CAULDRON);
		l.set(11, 0, 12, l.facing(Blocks.ANVIL, Direction.EAST));
		l.set(9, 0, 11, Blocks.GRINDSTONE.getDefaultState());
		l.set(14, 0, 11, Blocks.WATER_CAULDRON.getDefaultState().with(Properties.LEVEL_3, 3));
		l.set(9, 0, 14, Blocks.BARREL);
		l.set(14, 0, 14, Blocks.BARREL);
		l.set(11, 3, 12, Blocks.LANTERN.getDefaultState().with(LanternBlock.HANGING, true));

		// ---- 마구간 (뒤 왼쪽) x -16..-9, z -16..-9
		for (int x = -16; x <= -9; x++) {
			l.set(x, 0, -16, Blocks.OAK_FENCE);
			if (x != -12 && x != -13) l.set(x, 0, -9, Blocks.OAK_FENCE);
		}
		for (int z = -16; z <= -9; z++) {
			l.set(-16, 0, z, Blocks.OAK_FENCE);
			l.set(-9, 0, z, Blocks.OAK_FENCE);
		}
		l.set(-12, 0, -9, l.facing(Blocks.OAK_FENCE_GATE, Direction.SOUTH));
		l.set(-13, 0, -9, l.facing(Blocks.OAK_FENCE_GATE, Direction.SOUTH));
		l.fill(-15, -1, -15, -10, -1, -10, Blocks.COARSE_DIRT);
		l.fill(-15, 0, -15, -14, 0, -14, Blocks.HAY_BLOCK);
		l.set(-15, 1, -15, Blocks.HAY_BLOCK);
		l.set(-11, 0, -15, Blocks.HAY_BLOCK);
		l.set(-15, 0, -11, Blocks.WATER_CAULDRON.getDefaultState().with(Properties.LEVEL_3, 3));
		l.set(-14, 0, -11, Blocks.WATER_CAULDRON.getDefaultState().with(Properties.LEVEL_3, 3));

		// ---- 우물 (뒤 오른쪽) 중심 (-13, 13)
		int wx = -13, wz = 13;
		l.fill(wx - 1, -1, wz - 1, wx + 1, 0, wz + 1, Blocks.COBBLESTONE);
		l.set(wx, -1, wz, Blocks.WATER);
		l.set(wx, 0, wz, Blocks.WATER);
		for (int sx = -1; sx <= 1; sx += 2)
			for (int sz = -1; sz <= 1; sz += 2) l.fill(wx + sx, 1, wz + sz, wx + sx, 2, wz + sz, Blocks.OAK_FENCE);
		l.fill(wx - 1, 3, wz - 1, wx + 1, 3, wz + 1, Blocks.OAK_SLAB);
		l.set(wx, 2, wz, Blocks.LANTERN.getDefaultState().with(LanternBlock.HANGING, true));
		// 우물 옆 나무 상자들
		l.set(wx + 3, 0, wz + 3, Blocks.BARREL);
		l.set(wx + 4, 0, wz + 3, Blocks.BARREL);
		l.set(wx + 3, 1, wz + 3, Blocks.BARREL);
		l.set(wx + 3, 0, wz + 4, Blocks.HAY_BLOCK);

		// ---- 성벽 안쪽 횃불 + 깃발(양털 현수막)
		for (int i = -16; i <= 16; i += 4) {
			if (Math.abs(i) > 3) l.set(H - 1, 4, i, l.facing(Blocks.WALL_TORCH, Direction.WEST));
			l.set(-H + 1, 4, i, l.facing(Blocks.WALL_TORCH, Direction.EAST));
			l.set(i, 4, H - 1, l.facing(Blocks.WALL_TORCH, Direction.NORTH));
			l.set(i, 4, -H + 1, l.facing(Blocks.WALL_TORCH, Direction.SOUTH));
		}
		for (int i : new int[]{-10, 10}) {
			l.fill(i, 3, H - 1, i, 6, H - 1, wool);
			l.fill(i, 3, -H + 1, i, 6, -H + 1, wool);
		}
	}
}
