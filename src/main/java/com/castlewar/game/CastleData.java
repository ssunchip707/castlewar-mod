package com.castlewar.game;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/** 성 하나의 위치 정보. 성은 X축을 따라 마주보고 있다. */
public class CastleData {
	/** 성벽 반경 (성벽은 center ± HALF) */
	public static final int HALF = 20;
	/** 꼭짓점 탑 반경 */
	public static final int TOWER_HALF = 3;
	/** 탑까지 포함한 성 외곽 반경 */
	public static final int OUTER = HALF + TOWER_HALF;
	/** 몬스터 소환 가능 구역 반경 */
	public static final int ZONE = OUTER + 22;
	public static final int WALL_HEIGHT = 8;
	public static final int TOWER_HEIGHT = 14;
	public static final int GATE_HALF_WIDTH = 2;
	public static final int GATE_HEIGHT = 6;

	public final CwTeam team;
	/** 바닥 위 첫 칸 (지면) 기준 성 중앙 */
	public final BlockPos center;
	/** +1 이면 +X 방향으로 상대 성이 있음 */
	public final int facing;

	public CastleData(CwTeam team, BlockPos center, int facing) {
		this.team = team;
		this.center = center;
		this.facing = facing;
	}

	public BlockPos gateMin() {
		return new BlockPos(center.getX() + facing * HALF, center.getY(), center.getZ() - GATE_HALF_WIDTH);
	}

	public BlockPos gateMax() {
		return new BlockPos(center.getX() + facing * HALF, center.getY() + GATE_HEIGHT - 1, center.getZ() + GATE_HALF_WIDTH);
	}

	public Box gateBox() {
		BlockPos a = gateMin(), b = gateMax();
		return new Box(a.getX(), a.getY(), a.getZ(), b.getX() + 1, b.getY() + 1, b.getZ() + 1);
	}

	/** 성문 바로 바깥 (몬스터가 걸어갈 목표 지점) */
	public Vec3d gateFront() {
		return new Vec3d(center.getX() + facing * (HALF + 2) + 0.5, center.getY(), center.getZ() + 0.5);
	}

	/** 중앙 타워: 반경 5 (11x11), 나선 계단 19칸, 지붕 높이 */
	public static final int KEEP_HALF = 5;
	public static final int KEEP_STEPS = 20;
	public static final int KEEP_ROOF = KEEP_STEPS - 1;

	/** 코어 3x3x3 의 아래 중앙 (중앙 타워 꼭대기) */
	public BlockPos corePos() {
		return center.up(KEEP_ROOF + 1);
	}

	public Vec3d coreVec() {
		return Vec3d.ofBottomCenter(corePos());
	}

	/** 공격할 플레이어가 없을 때 몬스터가 모이는 곳 (중앙 타워 입구 앞) */
	public Vec3d idlePoint() {
		return Vec3d.ofBottomCenter(center.add(facing * (KEEP_HALF + 3), 0, 0));
	}

	public BlockPos spawnPoint() {
		return center.add(-facing * (KEEP_HALF + 4), 0, 0);
	}

	/** 포탑 스켈레톤이 서는 위치 (index 0..3) */
	public BlockPos towerTop(int index) {
		int sx = (index & 1) == 0 ? 1 : -1;
		int sz = (index & 2) == 0 ? 1 : -1;
		return new BlockPos(center.getX() + sx * HALF, center.getY() + TOWER_HEIGHT, center.getZ() + sz * HALF);
	}

	public String towerName(int index) {
		int sx = (index & 1) == 0 ? 1 : -1;
		int sz = (index & 2) == 0 ? 1 : -1;
		String fb = (sx == facing) ? "앞" : "뒤";
		String lr = (sz > 0) == (facing > 0) ? "오른쪽" : "왼쪽";
		return fb + " " + lr + " 탑";
	}

	/** 탑 포함 성 외곽 안쪽인지 (높이 무관) */
	public boolean insideOuter(BlockPos pos) {
		return Math.abs(pos.getX() - center.getX()) <= OUTER && Math.abs(pos.getZ() - center.getZ()) <= OUTER;
	}

	public boolean insideOuterProtected(BlockPos pos) {
		return insideOuter(pos) && pos.getY() >= center.getY() - 1 && pos.getY() <= center.getY() + KEEP_ROOF + 8;
	}

	public boolean insideCore(BlockPos pos) {
		BlockPos c = corePos();
		return Math.abs(pos.getX() - c.getX()) <= 1 && Math.abs(pos.getZ() - c.getZ()) <= 1
				&& pos.getY() >= c.getY() && pos.getY() <= c.getY() + 2;
	}

	public NbtCompound toNbt() {
		NbtCompound n = new NbtCompound();
		n.putString("team", team.id);
		n.putLong("center", center.asLong());
		n.putInt("facing", facing);
		return n;
	}

	public static CastleData fromNbt(NbtCompound n) {
		CwTeam t = CwTeam.byId(n.getString("team"));
		if (t == null) return null;
		return new CastleData(t, BlockPos.fromLong(n.getLong("center")), n.getInt("facing"));
	}
}
