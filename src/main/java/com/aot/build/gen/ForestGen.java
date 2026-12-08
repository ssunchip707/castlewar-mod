package com.aot.build.gen;

import java.util.List;

import static com.aot.build.gen.Gen.*;

/** 성 밖 거대수 숲: 거대수(간격 ~22칸) + 작은 나무/덤불/쓰러진 통나무/이끼 바위 */
final class ForestGen {
	private static final int GIANT = 22;
	private static final int SMALL = 7;
	private final MapPlan p;
	private final Sink s;

	ForestGen(MapPlan p, Sink s) {
		this.p = p;
		this.s = s;
	}

	void jobs(List<Runnable> jobs) {
		int F = p.F;
		// 거대수 먼저 (작은 나무가 줄기 속에 생기지 않게 작은 나무는 빈 땅에만)
		for (int gx = Math.floorDiv(-F, GIANT); gx <= F / GIANT; gx++)
			for (int gz = Math.floorDiv(-F, GIANT); gz <= F / GIANT; gz++) {
				int x = gx * GIANT + (int) ((f(gx, gz, 101) - 0.5) * GIANT * 0.6);
				int z = gz * GIANT + (int) ((f(gx, gz, 102) - 0.5) * GIANT * 0.6);
				if (!inForest(x, z, 12, 10)) continue;
				if (h(gx, gz, 103) < 18) continue; // 빈터
				final int fx = x, fz = z;
				jobs.add(() -> Trees.giant(s, fx, fz, 200 + (fx * 7 + fz * 13) % 50));
			}
		int band = 8 * SMALL;
		for (int bx = Math.floorDiv(-F, band); bx <= F / band; bx++)
			for (int bz = Math.floorDiv(-F, band); bz <= F / band; bz++) {
				final int x0 = bx * band, z0 = bz * band;
				jobs.add(() -> smallBlock(x0, z0, band));
			}
	}

	/** margin = 숲 시작선에서 더 들어간 거리, road = 숲길에서 떨어질 거리 */
	private boolean inForest(int x, int z, int margin, int road) {
		if (Math.abs(x) > p.F - 3 || Math.abs(z) > p.F - 3) return false;
		if (dist(x, z) < p.forestStart() + margin) return false;
		if (z > p.R && Math.abs(x) < road) return false;
		return true;
	}

	private boolean free(int x, int z, int r) {
		for (int dx = -r; dx <= r; dx++)
			for (int dz = -r; dz <= r; dz++) {
				String b = s.get(x + dx, 1, z + dz);
				if (!b.equals("air") && !b.endsWith("grass") && !b.endsWith("fern")) return false;
			}
		return true;
	}

	private void smallBlock(int x0, int z0, int size) {
		for (int x = x0; x < x0 + size; x += SMALL)
			for (int z = z0; z < z0 + size; z += SMALL) {
				int gx = Math.floorDiv(x, SMALL), gz = Math.floorDiv(z, SMALL);
				int tx = x + h(gx, gz, 110) % SMALL, tz = z + h(gx, gz, 111) % SMALL;
				if (!inForest(tx, tz, 0, 6)) continue;
				int roll = h(gx, gz, 112);
				if (roll >= 55) continue;
				if (!free(tx, tz, 2)) continue;
				if (!s.get(tx, -1, tz).equals("grass_block") && !s.get(tx, -1, tz).equals("podzol") && !s.get(tx, -1, tz).equals("coarse_dirt")
						&& !s.get(tx, -1, tz).equals("moss_block") && !s.get(tx, -1, tz).equals("rooted_dirt")) continue;
				for (int y = 0; y <= 1; y++) s.set(tx, y, tz, "air");
				if (roll < 16) Trees.spruce(s, tx, tz, gx * 3 + gz);
				else if (roll < 28) Trees.oak(s, tx, tz, gx + gz * 5);
				else if (roll < 36) Trees.birch(s, tx, tz, gx * 7 + gz);
				else if (roll < 47) Trees.bush(s, tx, tz, gx + gz);
				else if (roll < 51) fallenLog(tx, tz, gx, gz);
				else boulder(tx, tz, gx, gz);
			}
	}

	private void fallenLog(int x, int z, int gx, int gz) {
		boolean alongX = h(gx, gz, 113) < 50;
		int len = 4 + h(gx, gz, 114) % 4;
		String wood = h(gx, gz, 115) < 50 ? "spruce_log" : "oak_log";
		for (int t = 0; t < len; t++) {
			int lx = x + (alongX ? t : 0), lz = z + (alongX ? 0 : t);
			if (!s.get(lx, 0, lz).equals("air") && !s.get(lx, 0, lz).endsWith("grass") && !s.get(lx, 0, lz).endsWith("fern")) break;
			s.set(lx, 0, lz, log(wood, alongX ? 'x' : 'z'));
			if (h(lx, lz, 116) < 40) s.set(lx, 1, lz, "moss_carpet");
		}
	}

	private void boulder(int x, int z, int gx, int gz) {
		double r = 1.2 + f(gx, gz, 117) * 1.3;
		int ir = (int) Math.ceil(r);
		for (int dx = -ir; dx <= ir; dx++)
			for (int dy = 0; dy <= ir; dy++)
				for (int dz = -ir; dz <= ir; dz++) {
					if (dx * dx + dy * dy * 1.6 + dz * dz > r * r) continue;
					s.set(x + dx, dy, z + dz, pick(h(x + dx, dy, z + dz, 118), 45, "mossy_cobblestone", 35, "cobblestone", 20, "andesite"));
					if (dy == ir - 1 && h(x + dx, z + dz, 119) < 50) s.set(x + dx, dy + 1, z + dz, "moss_carpet");
				}
	}
}
