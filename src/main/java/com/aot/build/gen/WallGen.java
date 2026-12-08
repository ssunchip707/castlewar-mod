package com.aot.build.gen;

import java.util.List;

import static com.aot.build.gen.Gen.*;

/**
 * 월 마리아 성벽.
 * 바깥면: 아래쪽 경사 받침(조약돌/이끼), 석재 벽돌 + 금/이끼, 12칸마다 띠, 18칸마다 기둥(필라스터)과 깃발,
 * 꼭대기: 처마 돌출 계단, 총안 흉벽, 대포, 안쪽 난간과 랜턴.
 * 남쪽에 아치형 대문 + 문루(게이트하우스) + 들어올린 쇠창살. 안쪽에 나선계단 탑 5개.
 */
final class WallGen {
	private static final int PIL_EVERY = 18;
	private final MapPlan p;
	private final Sink s;
	private final int R, H;
	/** 문루 범위 */
	private final int gx = 13, gz0, gz1, gTop;

	WallGen(MapPlan p, Sink s) {
		this.p = p;
		this.s = s;
		this.R = p.R;
		this.H = p.H;
		this.gz0 = R - 9;
		this.gz1 = R + 9;
		this.gTop = H + 5;
	}

	boolean touches(int tx, int tz, int size) {
		double near = Double.MAX_VALUE, far = 0;
		for (int cx : new int[]{tx, tx + size - 1})
			for (int cz : new int[]{tz, tz + size - 1}) far = Math.max(far, dist(cx, cz));
		int nx = Math.max(tx, Math.min(0, tx + size - 1));
		int nz = Math.max(tz, Math.min(0, tz + size - 1));
		near = dist(nx, nz);
		boolean ring = near <= R + 14 && far >= R - 14;
		boolean gate = tx + size - 1 >= -gx - 2 && tx <= gx + 2 && tz + size - 1 >= gz0 - 2 && tz <= gz1 + 2;
		return ring || gate;
	}

	double rOut(int y) {
		return R + 5 + (y < 6 ? (6 - y) * 0.5 : 0);
	}

	double rIn(int y) {
		return R - 5 - (y < 3 ? (3 - y) * 0.4 : 0);
	}

	static int arch(int x) {
		return 11 + (int) Math.round(Math.sqrt(36 - x * x));
	}

	void tile(int x0, int z0, int size) {
		for (int x = x0; x < x0 + size; x++)
			for (int z = z0; z < z0 + size; z++) column(x, z);
	}

	private boolean inGatehouse(int x, int z) {
		return Math.abs(x) <= gx && z >= gz0 && z <= gz1;
	}

	private void column(int x, int z) {
		double d = dist(x, z);
		boolean gh = inGatehouse(x, z);
		if (!gh && (d < R - 12 || d > R + 12)) return;

		double a = Math.atan2(x, z); // 0 = 남쪽(성문)
		int arcMid = (int) Math.floor(a * R);
		int arcOut = (int) Math.floor(a * (R + 5));
		int arcIn = (int) Math.floor(a * (R - 5));
		int pilIdx = Math.floorMod((int) Math.round(a * R), PIL_EVERY);
		boolean pil = pilIdx < 3;
		String out = dir(x, z), in = opposite(out);
		char radial = axis(x, z);
		boolean cannon = Math.floorMod(arcMid, 24) == 12 && !(Math.abs(x) <= gx + 2 && z > 0);
		int q = Math.floorMod(arcOut, 3);

		for (int y = -4; y <= gTop + 3; y++) {
			String st = null;
			double ro = rOut(y), ri = rIn(y);
			double roEff = ro + (pil && y >= 6 && y <= H - 6 ? 1.5 : 0);

			if (y <= H - 1 && d >= ri && d < roEff) {
				if (d >= roEff - 1.3) st = pil && y >= 6 && y <= H - 6 ? pilaster(x, y, z) : outer(x, y, z);
				else if (d < ri + 1.3) st = inner(x, y, z);
				else st = y == H - 1 ? "smooth_stone" : "stone";
				if (y == H - 6 && pil && d >= ro && d < roEff) st = "polished_andesite";
			}
			// 처마: 꼭대기 바깥으로 한 칸 돌출된 거꾸로 계단
			if (y == H - 1 && d >= ro && d < ro + 1) st = stairs("stone_brick_stairs", in, true);
			// 바깥 흉벽 + 총안
			if (d >= ro - 1.2 && d < ro + 1) {
				if (y == H) st = "stone_bricks";
				if (y == H + 1) st = q < 2 ? "stone_bricks" : null;
				if (y == H + 2 && q < 2) st = slab("stone_brick_slab", false);
			}
			// 안쪽 난간 + 랜턴
			if (d >= ri && d < ri + 1.2) {
				if (y == H) st = "stone_brick_wall";
				if (y == H + 1 && Math.floorMod(arcIn, 12) == 0) st = "lantern";
			}
			// 안쪽 벽 횃불
			if (y == 3 && d >= ri - 1 && d < ri && Math.floorMod(arcIn, 10) == 5) st = facing("wall_torch", in);
			// 기둥 깃발 (초록 = 주둔병단)
			if (pilIdx == 1 && d >= R + 6.5 && d < R + 7.5 && y == H - 9) st = facing("green_wall_banner", out);
			// 대포
			if (cannon) {
				if (y == H && d >= R - 1 && d < R + 1) st = slab("dark_oak_slab", false);
				if (y == H + 1 && d >= R - 1 && d < ro + 1) st = log("polished_basalt", radial);
				if (y == H && d >= R - 3 && d < R - 2) st = "barrel[facing=up]";
			}

			// ---- 문루 / 성문 ----
			if (gh) st = gatehouse(x, y, z, st);
			if (z > 0 && Math.abs(x) <= MapPlan.GATE_HALF + 1 && z >= gz0 - 3 && z <= gz1 + 3) st = gate(x, y, z, st, d);

			if (st != null) s.set(x, y, z, st);
		}
	}

	private String outer(int x, int y, int z) {
		int r = h(x, y, z, 21);
		if (y < 6) return pick(r, 38 - y * 2, "mossy_cobblestone", 30, "cobblestone", 20, "stone", 12, "andesite");
		if (y % 12 == 0) return "polished_andesite";
		int moss = Math.max(0, 16 - y / 2);
		return pick(r, moss, "mossy_stone_bricks", 14, "cracked_stone_bricks", 3, "andesite", 100, "stone_bricks");
	}

	private String pilaster(int x, int y, int z) {
		if (y % 12 == 0) return "chiseled_stone_bricks";
		int r = h(x, y, z, 22);
		return pick(r, Math.max(0, 12 - y / 2), "mossy_stone_bricks", 10, "cracked_stone_bricks", 100, "stone_bricks");
	}

	private String inner(int x, int y, int z) {
		if (y % 12 == 0 && y > 0) return "polished_andesite";
		if (y < 2) return pick(h(x, y, z, 23), 50, "cobblestone", 50, "stone_bricks");
		return pick(h(x, y, z, 24), 12, "cracked_stone_bricks", Math.max(0, 10 - y / 3), "mossy_stone_bricks", 100, "stone_bricks");
	}

	private String gatehouse(int x, int y, int z, String st) {
		boolean edgeX = Math.abs(x) == gx, edgeZ0 = z == gz0, edgeZ1 = z == gz1;
		boolean face = edgeX || edgeZ0 || edgeZ1;
		if (y < -4) return st;
		if (y <= gTop) {
			if (!face) return y == gTop ? "smooth_stone" : "stone";
			boolean corner = Math.abs(x) >= gx - 1 && (z <= gz0 + 1 || z >= gz1 - 1);
			if (corner) return (y / 2) % 2 == 0 ? "polished_andesite" : "stone_bricks";
			if (y % 12 == 0 && y > 0) return "polished_andesite";
			// 화살 구멍
			int along = edgeX ? z : x;
			if ((y == H - 6 || y == H - 5 || y == H + 1 || y == H + 2) && Math.floorMod(along, 4) == 2) return "air";
			return outer(x, y, z);
		}
		if (y == gTop + 1 && face) return "stone_bricks";
		if (y == gTop + 2 && face) {
			int along = edgeX ? z : x;
			return Math.floorMod(along, 3) != 2 ? "stone_bricks" : null;
		}
		// 깃대
		if (x == 0 && z == R && y > gTop && y <= gTop + 9) return y == gTop + 9 ? "lantern" : "dark_oak_fence";
		if (x == 1 && z == R && y >= gTop + 5 && y <= gTop + 8) return "green_wool";
		if (x == 2 && z == R && y >= gTop + 6 && y <= gTop + 8) return "green_wool";
		return st;
	}

	private String gate(int x, int y, int z, String st, double d) {
		int ax = Math.abs(x);
		boolean solidHere = st != null && !st.startsWith("air");
		// 걷는 길은 문루를 관통
		if (inGatehouse(x, z) && z >= R - 1 && z <= R + 1 && y >= H && y <= H + 2 && ax <= gx) return "air";
		if (!(inGatehouse(x, z) || (d >= R - 12 && d <= R + 12))) return st;
		if (ax <= MapPlan.GATE_HALF) {
			int top = arch(x);
			if (y == -1) return pick(h(x, z, 25), 50, "stone_bricks", 30, "cobblestone", 20, "polished_andesite");
			if (y >= 0 && y <= top) {
				// 들어올린 쇠창살
				if (z == R + 3 && y >= top - 3) return "iron_bars";
				if (x == 0 && y == top && (z == R - 5 || z == R || z == R + 6)) return "lantern[hanging=true]";
				return "air";
			}
			if (y == top + 1 && solidHere) return (x % 2 == 0) ? "chiseled_stone_bricks" : "polished_andesite";
		} else if (ax == MapPlan.GATE_HALF + 1 && y >= 0 && y <= arch(MapPlan.GATE_HALF) && solidHere) {
			return (y % 2 == 0) ? "chiseled_stone_bricks" : "polished_andesite";
		}
		return st;
	}

	/** 나선계단 탑 5개 + 문루 바깥 깃발 */
	void extraJobs(List<Runnable> jobs) {
		int ri = R - 5;
		jobs.add(() -> tower(ri, 0, -1, 0));
		jobs.add(() -> tower(-ri, 0, 1, 0));
		jobs.add(() -> tower(0, -ri, 0, 1));
		for (int sx : new int[]{-24, 24}) {
			int pz = (int) Math.floor(Math.sqrt((double) ri * ri - sx * sx));
			jobs.add(() -> tower(sx, pz, 0, -1));
		}
		jobs.add(() -> {
			for (int bx : new int[]{-8, 8})
				for (int by : new int[]{H - 3, H + 2}) s.set(bx, by, gz1 + 1, facing("green_wall_banner", "south"));
		});
	}

	/** (px,pz)=안쪽 벽면 위 한 점, (ix,iz)=마을 쪽 방향 */
	void tower(int px, int pz, int ix, int iz) {
		int tx = -iz, tz = ix; // 접선 방향
		int[][] ring = {{0, 5}, {1, 5}, {2, 5}, {2, 4}, {2, 3}, {2, 2}, {2, 1}, {1, 1}, {0, 1}, {-1, 1}, {-2, 1}, {-2, 2}, {-2, 3}, {-2, 4}, {-2, 5}, {-1, 5}};
		// 위쪽 난간 자리 비우기
		for (int u = -3; u <= 3; u++)
			for (int v = -2; v <= 6; v++)
				for (int y = H; y <= H + 2; y++) s.set(px + u * tx + v * ix, y, pz + u * tz + v * iz, "air");

		for (int u = -3; u <= 3; u++) {
			for (int v = -2; v <= 6; v++) {
				int wx = px + u * tx + v * ix, wz = pz + u * tz + v * iz;
				boolean interior = Math.abs(u) <= 2 && v >= 1 && v <= 5;
				boolean pillar = Math.abs(u) <= 1 && v >= 2 && v <= 4;
				s.set(wx, -1, wz, "stone_bricks");
				for (int y = 0; y <= H - 1; y++) {
					String st;
					if (y == H - 1) st = "smooth_stone";
					else if (pillar) st = y % 8 == 4 ? "glowstone" : "stone_bricks";
					else if (interior) st = "air";
					else {
						boolean corner = Math.abs(u) == 3 && (v == 6 || v == -2);
						st = corner ? ((y / 2) % 2 == 0 ? "polished_andesite" : "stone_bricks") : inner(wx, y, wz);
						boolean slit = y % 8 >= 5 && y % 8 <= 6 && ((v == 6 && u == 0) || (Math.abs(u) == 3 && v == 3));
						if (slit) st = "air";
						if (v == 6 && u == 0 && y <= 1) st = "air"; // 출입문
					}
					s.set(wx, y, wz, st);
				}
				// 옥상 난간
				boolean edge = (Math.abs(u) == 3 && v >= 0) || v == 6;
				if (edge) s.set(wx, H, wz, "stone_brick_wall");
				if (Math.abs(u) == 3 && v == 6) s.set(wx, H + 1, wz, "lantern");
			}
		}
		// 계단
		for (int i = 0; i <= H - 1; i++) {
			int[] c = ring[i % 16], n = ring[(i + 1) % 16];
			int wx = px + c[0] * tx + c[1] * ix, wz = pz + c[0] * tz + c[1] * iz;
			int nx = px + n[0] * tx + n[1] * ix, nz = pz + n[0] * tz + n[1] * iz;
			s.set(wx, i, wz, stairs("stone_brick_stairs", dir(nx - wx, nz - wz), false));
			if (i == H - 3 || i == H - 2) s.set(wx, H - 1, wz, "air");
		}
		// 문 앞 랜턴
		int dx = px + 6 * ix + tx, dz = pz + 6 * iz + tz;
		s.set(dx + ix, 2, dz + iz, facing("wall_torch", dir(ix, iz)));
	}
}
