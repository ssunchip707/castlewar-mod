package com.aot.build.gen;

import static com.aot.build.gen.Gen.*;

/** 나무 생성 도우미 (마을 나무, 숲의 작은 나무, 거대수) */
final class Trees {
	private Trees() {}

	static void blob(Sink s, int cx, int cy, int cz, double rx, double ry, double rz, String leaf, int salt) {
		int ix = (int) Math.ceil(rx), iy = (int) Math.ceil(ry), iz = (int) Math.ceil(rz);
		for (int x = -ix; x <= ix; x++)
			for (int y = -iy; y <= iy; y++)
				for (int z = -iz; z <= iz; z++) {
					double v = (x * x) / (rx * rx) + (y * y) / (ry * ry) + (z * z) / (rz * rz);
					if (v > 1.0) continue;
					// 가장자리는 듬성듬성
					if (v > 0.7 && h(cx + x, cy + y, cz + z, salt) < 35) continue;
					String cur = s.get(cx + x, cy + y, cz + z);
					if (cur.endsWith("_log") || cur.endsWith("_wood")) continue;
					s.set(cx + x, cy + y, cz + z, leaf);
				}
	}

	static void oak(Sink s, int x, int z, int seed) {
		int hgt = 4 + h(x, z, seed) % 3;
		for (int y = 0; y < hgt; y++) s.set(x, y, z, log("oak_log", 'y'));
		blob(s, x, hgt, z, 2.6, 2.2, 2.6, leaves("oak_leaves"), seed + 1);
		s.set(x, hgt, z, log("oak_log", 'y'));
	}

	static void birch(Sink s, int x, int z, int seed) {
		int hgt = 6 + h(x, z, seed) % 3;
		for (int y = 0; y < hgt; y++) s.set(x, y, z, log("birch_log", 'y'));
		blob(s, x, hgt - 1, z, 2.0, 2.8, 2.0, leaves("birch_leaves"), seed + 1);
		s.set(x, hgt - 1, z, log("birch_log", 'y'));
	}

	static void spruce(Sink s, int x, int z, int seed) {
		int hgt = 8 + h(x, z, seed) % 5;
		for (int y = 0; y < hgt; y++) s.set(x, y, z, log("spruce_log", 'y'));
		String leaf = leaves("spruce_leaves");
		for (int y = 2; y <= hgt + 1; y++) {
			int fromTop = hgt + 1 - y;
			double r = fromTop <= 1 ? 0.6 : 1.0 + (fromTop % 3) * 0.7 + fromTop * 0.12;
			int ir = (int) Math.ceil(r);
			for (int dx = -ir; dx <= ir; dx++)
				for (int dz = -ir; dz <= ir; dz++) {
					if (dx * dx + dz * dz > r * r + 0.3) continue;
					if (dx == 0 && dz == 0 && y < hgt) continue;
					s.set(x + dx, y, z + dz, leaf);
				}
		}
	}

	/** 덤불 */
	static void bush(Sink s, int x, int z, int seed) {
		blob(s, x, 0, z, 1.5, 1.2, 1.5, leaves(h(x, z, seed) < 50 ? "oak_leaves" : "azalea_leaves"), seed);
	}

	/**
	 * 거대수: 뿌리가 퍼진 굵은 줄기, 중간부터 사방으로 뻗는 가지, 가지 끝과 꼭대기에 큰 잎 덩어리.
	 * 입체기동으로 나무 사이를 날아다닐 수 있게 가지는 높게, 줄기 사이는 넓게.
	 */
	static void giant(Sink s, int x, int z, int seed) {
		double rnd = f(x, z, seed);
		int hgt = 30 + (int) (rnd * 16);
		double r = 2.2 + f(x, z, seed + 1) * 1.4;
		String wood = f(x, z, seed + 2) < 0.6 ? "spruce_wood" : "dark_oak_wood";
		String leafA = leaves(f(x, z, seed + 3) < 0.5 ? "dark_oak_leaves" : "spruce_leaves");
		String leafB = leaves("oak_leaves");

		// 바닥 이끼
		int gr = (int) r + 5;
		for (int dx = -gr; dx <= gr; dx++)
			for (int dz = -gr; dz <= gr; dz++) {
				if (dx * dx + dz * dz > gr * gr) continue;
				int roll = h(x + dx, z + dz, seed + 4);
				if (roll < 45) s.set(x + dx, -1, z + dz, roll < 25 ? "moss_block" : "rooted_dirt");
				if (roll < 15 && s.get(x + dx, 0, z + dz).equals("air")) s.set(x + dx, 0, z + dz, "moss_carpet");
			}

		// 줄기 (아래로 갈수록 두꺼움)
		for (int y = -1; y < hgt; y++) {
			double ry = r + (y < 5 ? (5 - y) * 0.45 : 0) - y * 0.02;
			int ir = (int) Math.ceil(ry);
			for (int dx = -ir; dx <= ir; dx++)
				for (int dz = -ir; dz <= ir; dz++)
					if (dx * dx + dz * dz <= ry * ry) s.set(x + dx, y, z + dz, wood);
		}
		// 뿌리 4~6개
		int roots = 4 + h(x, z, seed + 5) % 3;
		for (int i = 0; i < roots; i++) {
			double ang = (i + f(x, z, seed + 10 + i) * 0.6) * Math.PI * 2 / roots;
			int len = 5 + h(x, z, seed + 20 + i) % 4;
			for (int t = 0; t <= len; t++) {
				double px = x + Math.cos(ang) * (r + t), pz = z + Math.sin(ang) * (r + t);
				int py = Math.max(-1, 2 - t / 2);
				for (int yy = -1; yy <= py; yy++) s.set((int) Math.round(px), yy, (int) Math.round(pz), wood);
			}
		}
		// 가지
		int branches = 5 + h(x, z, seed + 6) % 4;
		for (int i = 0; i < branches; i++) {
			double ang = (i + f(x, z, seed + 30 + i) * 0.7) * Math.PI * 2 / branches;
			int by = (int) (hgt * (0.45 + 0.45 * f(x, z, seed + 40 + i)));
			int len = 7 + h(x, z, seed + 50 + i) % 6;
			double ex = 0, ez = 0;
			int ey = by;
			for (int t = 0; t <= len; t++) {
				ex = x + Math.cos(ang) * (r + t);
				ez = z + Math.sin(ang) * (r + t);
				ey = by + t / 3;
				s.set((int) Math.round(ex), ey, (int) Math.round(ez), wood);
				if (t < len / 2) s.set((int) Math.round(ex), ey - 1, (int) Math.round(ez), wood);
			}
			blob(s, (int) Math.round(ex), ey + 1, (int) Math.round(ez), 4.5, 2.8, 4.5, i % 3 == 0 ? leafB : leafA, seed + 60 + i);
		}
		// 꼭대기 수관
		blob(s, x, hgt, z, 8.0, 4.5, 8.0, leafA, seed + 7);
		blob(s, x + 2, hgt + 3, z - 1, 5.0, 3.0, 5.0, leafA, seed + 8);
	}
}
