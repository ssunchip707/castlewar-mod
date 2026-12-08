package com.aot.build.gen;

import java.util.List;

import static com.aot.build.gen.Gen.*;

/**
 * 성벽 안 마을. 24칸 격자 (도로 5칸 + 집터 19칸), 가운데 분수 광장,
 * 광장 북쪽 교회, 성문 쪽 대로 양옆 주둔병단 본부, 광장 주변 시장, 바깥쪽 농장.
 */
final class TownGen {
	static final int L = 24;
	static final int PLAZA = 22;
	private final MapPlan p;
	private final Sink s;
	private final int R;

	TownGen(MapPlan p, Sink s) {
		this.p = p;
		this.s = s;
		this.R = p.R;
	}

	static int band(int c) {
		return Math.floorMod(c + 2, L);
	}

	static boolean road(int c) {
		return band(c) <= 4;
	}

	// ------------------------------------------------------------ 바닥 (성벽보다 먼저)

	void groundJobs(List<Runnable> jobs) {
		int tile = 16;
		int lo = Math.floorDiv(-R, tile) * tile;
		for (int tx = lo; tx <= R; tx += tile)
			for (int tz = lo; tz <= R; tz += tile) {
				final int x0 = tx, z0 = tz;
				jobs.add(() -> {
					for (int x = x0; x < x0 + tile; x++)
						for (int z = z0; z < z0 + tile; z++) ground(x, z);
				});
			}
		jobs.add(this::plaza);
	}

	private void ground(int x, int z) {
		double d = dist(x, z);
		if (d >= R - 5) return;
		if (d < PLAZA) return;
		if (d >= R - 10) {
			// 성벽 아래 순환로
			s.set(x, -1, z, pick(h(x, z, 31), 45, "dirt_path", 25, "gravel", 20, "coarse_dirt", 10, "cobblestone"));
			s.set(x, 0, z, "air");
			return;
		}
		boolean rx = road(x), rz = road(z);
		if (!rx && !rz) return;
		boolean curb = (rx && !rz && (band(x) == 0 || band(x) == 4)) || (rz && !rx && (band(z) == 0 || band(z) == 4));
		String st = curb ? pick(h(x, z, 32), 70, "stone_bricks", 20, "mossy_stone_bricks", 10, "cracked_stone_bricks")
				: pick(h(x, z, 33), 40, "cobblestone", 20, "stone", 18, "andesite", 12, "gravel", 10, "mossy_cobblestone");
		s.set(x, -1, z, st);
		s.set(x, 0, z, "air");
		// 가로등
		boolean lamp = (rx && !rz && band(x) == 0 && band(z) == 14) || (rz && !rx && band(z) == 0 && band(x) == 14);
		if (lamp) lamp(x, z);
	}

	private void lamp(int x, int z) {
		s.set(x, 0, z, "stone_brick_wall");
		s.set(x, 1, z, "dark_oak_fence");
		s.set(x, 2, z, "dark_oak_fence");
		s.set(x, 3, z, "lantern");
	}

	private void plaza() {
		for (int x = -PLAZA; x <= PLAZA; x++)
			for (int z = -PLAZA; z <= PLAZA; z++) {
				double d = dist(x, z);
				if (d >= PLAZA) continue;
				s.set(x, 0, z, "air");
				s.set(x, 1, z, "air");
				int ring = (int) d;
				String st = ring % 5 == 0 ? "polished_andesite"
						: pick(h(x, z, 34), 55, "stone_bricks", 25, "andesite", 10, "cracked_stone_bricks", 10, "tuff_bricks");
				s.set(x, -1, z, st);
				if (d < 4.6) {
					s.set(x, -1, z, "stone_bricks");
					s.set(x, 0, z, "water");
				} else if (d < 5.6) {
					s.set(x, 0, z, "stone_bricks");
					s.set(x, 1, z, slab("stone_brick_slab", false));
				}
			}
		for (int y = 0; y <= 4; y++) s.set(0, y, 0, y == 4 ? "chiseled_stone_bricks" : (y % 2 == 0 ? "stone_bricks" : "chiseled_stone_bricks"));
		s.set(0, 5, 0, "lantern");
		String[] dirs = {"north", "south", "east", "west"};
		for (String dd : dirs) s.set(dx(dd), 4, dz(dd), "water");
		// 광장 둘레 가로등
		for (int i = 0; i < 12; i++) {
			double a = i * Math.PI / 6 + Math.PI / 12;
			int lx = (int) Math.round(Math.sin(a) * (PLAZA - 2)), lz = (int) Math.round(Math.cos(a) * (PLAZA - 2));
			lamp(lx, lz);
		}
		// 벤치
		for (int i = 0; i < 8; i++) {
			double a = i * Math.PI / 4;
			int bx = (int) Math.round(Math.sin(a) * 10), bz = (int) Math.round(Math.cos(a) * 10);
			String face = dir(bx, bz); // 등받이가 바깥
			int tx = dz(face), tz = -dx(face);
			s.set(bx, 0, bz, stairs("spruce_stairs", face, false));
			s.set(bx + tx, 0, bz + tz, stairs("spruce_stairs", face, false));
		}
	}

	// ------------------------------------------------------------ 집터

	void lotJobs(List<Runnable> jobs) {
		int n = R / L + 2;
		int churchI = -1, churchJ = -2;
		int hqJ = Integer.MIN_VALUE;
		for (int j = -n; j <= n; j++) if (valid(0, j) && valid(-1, j)) hqJ = Math.max(hqJ, j);
		final int fhq = hqJ;
		for (int i = -n; i <= n; i++) {
			for (int j = -n; j <= n; j++) {
				final int fi = i, fj = j;
				int x0 = L * i + 3, z0 = L * j + 3;
				if (!valid(i, j)) {
					if (dist(x0 + 9, z0 + 9) < R + 6) jobs.add(() -> edgeGarden(x0, z0));
					continue;
				}
				double cd = dist(x0 + 9, z0 + 9);
				Runnable job;
				if (i == churchI && j == churchJ) job = () -> church(x0, z0);
				else if (j == fhq && (i == 0 || i == -1)) job = () -> hq(x0, z0, fi == 0 ? "west" : "east");
				else if (cd < 40) job = () -> market(x0, z0);
				else if (cd > R * 0.66 && h(fi, fj, 35) < 40) job = () -> farm(x0, z0);
				else if (h(fi, fj, 36) < 9) job = () -> park(x0, z0);
				else job = () -> houses(x0, z0, fi, fj);
				jobs.add(job);
			}
		}
	}

	private boolean valid(int i, int j) {
		int x0 = L * i + 3, z0 = L * j + 3;
		int lim = R - 13;
		if (dist(x0 + 9, z0 + 9) < PLAZA + 8) return false;
		for (int cx : new int[]{x0, x0 + 18})
			for (int cz : new int[]{z0, z0 + 18}) if (dist(cx, cz) >= lim) return false;
		return true;
	}

	/** 성벽 가까이 걸친 집터: 들어가는 사분면마다 작은 집, 나머지는 나무/풀 */
	private void edgeGarden(int x0, int z0) {
		int lim = R - 13;
		boolean[][] used = new boolean[19][19];
		for (int k = 0; k < 4; k++) {
			boolean top = k < 2;
			int hx = (k % 2 == 0) ? x0 : x0 + 10;
			int hz = top ? z0 : z0 + 10;
			boolean fits = true;
			for (int cx : new int[]{hx, hx + 8})
				for (int cz : new int[]{hz, hz + 8}) if (dist(cx, cz) >= lim || dist(cx, cz) < PLAZA + 4) fits = false;
			if (!fits) continue;
			new House(s, hx, hz + 1, 8, 7, top ? "north" : "south", 2, x0 * 3 + z0 * 5 + k).build();
			for (int x = 0; x < 9; x++) for (int z = 0; z < 9; z++) used[hx - x0 + x][hz - z0 + z] = true;
		}
		for (int x = x0; x <= x0 + 18; x++)
			for (int z = z0; z <= z0 + 18; z++) {
				if (used[x - x0][z - z0]) continue;
				double d = dist(x, z);
				if (d >= R - 12 || d < PLAZA + 2) continue;
				int r = h(x, z, 37);
				if (r < 3 && x % 4 == 0 && z % 4 == 0 && d < R - 15) Trees.oak(s, x, z, 38);
				else if (r < 25) s.set(x, 0, z, "short_grass");
				else if (r == 30) s.set(x, 0, z, "hay_block[axis=y]");
			}
	}

	private void houses(int x0, int z0, int i, int j) {
		int layout = h(i, j, 40);
		int seed = i * 31 + j * 17;
		if (layout < 22) {
			// 큰 집 하나 + 마당
			String front = new String[]{"north", "south", "east", "west"}[h(i, j, 41) % 4];
			int w = 11 + h(i, j, 42) % 3, d = 11 + h(i, j, 43) % 2;
			int hx = x0 + (19 - w) / 2, hz = z0 + (19 - d) / 2;
			new House(s, hx, hz, w, d, front, 2 + (h(i, j, 44) < 40 ? 1 : 0), seed).build();
			Trees.oak(s, x0 + 1, z0 + 1, seed);
			s.set(x0 + 17, 0, z0 + 17, "hay_block[axis=y]");
			s.set(x0 + 17, 0, z0 + 16, "composter");
		} else if (layout < 60) {
			// 같은 길을 보는 집 두 채
			boolean north = h(i, j, 45) < 50;
			for (int k = 0; k < 2; k++) {
				int w = 8 + h(i, j, 46 + k) % 2, d = 9 + h(i, j, 48 + k) % 3;
				int hx = k == 0 ? x0 : x0 + 18 - w + 1;
				int hz = north ? z0 + 1 : z0 + 18 - 1 - d + 1;
				new House(s, hx, hz, w, d, north ? "north" : "south", 2 + (h(i, j, 50 + k) < 35 ? 1 : 0), seed + k * 7).build();
				// 뒷마당 나무
				int tz = north ? z0 + 16 : z0 + 2;
				if (h(i, j, 52 + k) < 70) Trees.oak(s, hx + w / 2, tz, seed + k);
			}
		} else {
			// 네 채 (위 두 채는 북쪽, 아래 두 채는 남쪽을 봄)
			for (int k = 0; k < 4; k++) {
				boolean top = k < 2;
				int hx = (k % 2 == 0) ? x0 : x0 + 10;
				int hz = top ? z0 + 1 : z0 + 11;
				int w = 8 + (k % 2 == 0 ? 0 : 1) - (h(i, j, 55 + k) < 30 ? 1 : 0);
				new House(s, hx, hz, w, 7, top ? "north" : "south", 2 + (h(i, j, 60 + k) < 20 ? 1 : 0), seed + k * 11).build();
			}
		}
	}

	private void paving(int x0, int z0) {
		for (int x = x0; x <= x0 + 18; x++)
			for (int z = z0; z <= z0 + 18; z++)
				s.set(x, -1, z, pick(h(x, z, 70), 45, "cobblestone", 25, "stone_bricks", 15, "andesite", 15, "polished_andesite"));
	}

	private void market(int x0, int z0) {
		paving(x0, z0);
		String[][] colors = {{"red_wool", "white_wool"}, {"blue_wool", "white_wool"}, {"yellow_wool", "white_wool"}, {"green_wool", "white_wool"}, {"orange_wool", "white_wool"}};
		int[][] spots = {{x0 + 1, z0 + 1}, {x0 + 6, z0 + 1}, {x0 + 13, z0 + 1}, {x0 + 1, z0 + 13}, {x0 + 6, z0 + 13}, {x0 + 13, z0 + 13}, {x0 + 1, z0 + 7}, {x0 + 13, z0 + 7}};
		String[] goods = {"melon", "pumpkin", "hay_block[axis=y]", "barrel[facing=up]", "composter", "cake", "beehive[facing=south]", "bookshelf"};
		for (int k = 0; k < spots.length; k++) {
			int sx = spots[k][0], sz = spots[k][1];
			String[] c = colors[h(sx, sz, 71) % colors.length];
			for (int[] post : new int[][]{{0, 0}, {4, 0}, {0, 4}, {4, 4}})
				for (int y = 0; y <= 2; y++) s.set(sx + post[0], y, sz + post[1], "spruce_fence");
			for (int x = 0; x <= 4; x++)
				for (int z = 0; z <= 4; z++) s.set(sx + x, 3, sz + z, c[x % 2]);
			for (int x = 1; x <= 3; x++) s.set(sx + x, 0, sz + 1, slab("spruce_slab", true));
			s.set(sx + 2, 1, sz + 1, goods[h(sx, sz, 72) % goods.length]);
			s.set(sx + 1, 0, sz + 3, goods[h(sx, sz, 73) % goods.length]);
			s.set(sx + 3, 0, sz + 3, "barrel[facing=up]");
		}
		well(x0 + 9, z0 + 9);
	}

	void well(int cx, int cz) {
		for (int x = -1; x <= 1; x++)
			for (int z = -1; z <= 1; z++) {
				if (x == 0 && z == 0) {
					for (int y = -3; y <= -1; y++) s.set(cx, y, cz, "water");
					s.set(cx, 0, cz, "air");
				} else s.set(cx + x, 0, cz + z, "cobblestone");
			}
		for (int[] c : new int[][]{{-1, -1}, {1, -1}, {-1, 1}, {1, 1}})
			for (int y = 1; y <= 2; y++) s.set(cx + c[0], y, cz + c[1], "oak_fence");
		for (int x = -1; x <= 1; x++)
			for (int z = -1; z <= 1; z++) s.set(cx + x, 3, cz + z, slab("spruce_slab", false));
		s.set(cx, 2, cz, "lantern[hanging=true]");
	}

	private void park(int x0, int z0) {
		for (int x = x0; x <= x0 + 18; x++)
			for (int z = z0; z <= z0 + 18; z++) {
				boolean path = x == x0 + 9 || z == z0 + 9;
				if (path) s.set(x, -1, z, pick(h(x, z, 74), 60, "dirt_path", 40, "gravel"));
				else {
					int r = h(x, z, 75);
					if (r < 6) s.set(x, 0, z, pick(h(x, z, 76), 30, "poppy", 30, "dandelion", 20, "allium", 20, "azure_bluet"));
					else if (r < 30) s.set(x, 0, z, "short_grass");
				}
			}
		Trees.oak(s, x0 + 3, z0 + 3, 77);
		Trees.oak(s, x0 + 15, z0 + 4, 78);
		Trees.birch(s, x0 + 4, z0 + 15, 79);
		Trees.oak(s, x0 + 15, z0 + 15, 80);
		Trees.bush(s, x0 + 2, z0 + 12, 81);
		well(x0 + 9, z0 + 9);
		s.set(x0 + 9, -1, z0 + 9, "cobblestone");
		for (int k : new int[]{3, 14}) {
			s.set(x0 + 8, 0, z0 + k, stairs("spruce_stairs", "west", false));
			s.set(x0 + 10, 0, z0 + k, stairs("spruce_stairs", "east", false));
		}
	}

	private void farm(int x0, int z0) {
		int crop = h(x0, z0, 82) % 4;
		String[] crops = {"wheat[age=7]", "carrots[age=7]", "potatoes[age=7]", "beetroots[age=3]"};
		for (int x = x0; x <= x0 + 18; x++)
			for (int z = z0; z <= z0 + 18; z++) {
				boolean edge = x == x0 || x == x0 + 18 || z == z0 || z == z0 + 18;
				boolean barn = x >= x0 + 11 && z >= z0 + 10;
				if (edge) {
					boolean gate = z == z0 && Math.abs(x - (x0 + 5)) <= 1;
					if (!gate) s.set(x, 0, z, "oak_fence");
					continue;
				}
				if (barn) continue;
				if ((z - z0) % 4 == 2) {
					s.set(x, -1, z, "water");
				} else {
					s.set(x, -1, z, "farmland[moisture=7]");
					s.set(x, 0, z, (x / 5) % 2 == 0 ? crops[crop] : crops[(crop + 1) % 4]);
				}
			}
		new House(s, x0 + 11, z0 + 10, 7, 8, "west", 1, x0 + z0).style(House.Style.BARN).build();
		// 허수아비
		int sx = x0 + 5, sz = z0 + 7;
		s.set(sx, 0, sz, "oak_fence");
		s.set(sx, 1, sz, "hay_block[axis=y]");
		s.set(sx, 2, sz, "carved_pumpkin[facing=south]");
		s.set(x0 + 9, 0, z0 + 16, "hay_block[axis=x]");
		s.set(x0 + 9, 1, z0 + 16, "hay_block[axis=z]");
	}

	private void hq(int x0, int z0, String front) {
		paving(x0, z0);
		// 본부 건물: 대로 반대쪽에 붙여 짓고 대로 쪽은 연병장
		int w = 11, d = 15;
		int hx = front.equals("west") ? x0 + 7 : x0 + 1;
		int hz = z0 + 2;
		new House(s, hx, hz, w, d, front, 3, x0 * 7 + z0).style(House.Style.STONE).build();
		int yardX = front.equals("west") ? x0 + 1 : x0 + 13;
		// 깃발
		for (int z = z0 + 2; z <= z0 + 16; z += 4) {
			for (int y = 0; y <= 3; y++) s.set(yardX, y, z, "dark_oak_fence");
			s.set(yardX, 4, z, "green_wool");
			s.set(yardX + (front.equals("west") ? 1 : -1), 4, z, "green_wool");
			s.set(yardX + (front.equals("west") ? 1 : -1), 3, z, "green_wool");
		}
		// 훈련용 허수아비 + 과녁
		for (int k = 0; k < 3; k++) {
			int tx = yardX + (front.equals("west") ? 3 : -3), tz = z0 + 4 + k * 5;
			s.set(tx, 0, tz, "oak_fence");
			s.set(tx, 1, tz, "hay_block[axis=y]");
			s.set(tx, 2, tz, "carved_pumpkin[facing=" + front + "]");
			s.set(tx + (front.equals("west") ? 2 : -2), 0, tz + 2, "target");
		}
		s.set(yardX + (front.equals("west") ? 4 : -4), 0, z0 + 1, "barrel[facing=up]");
		s.set(yardX + (front.equals("west") ? 4 : -4), 1, z0 + 1, "barrel[facing=up]");
		s.set(yardX + (front.equals("west") ? 3 : -3), 0, z0 + 1, "hay_block[axis=y]");
	}

	/** 교회: 신랑(nave) + 앞쪽(남쪽) 종탑과 첨탑 */
	private void church(int x0, int z0) {
		paving(x0, z0);
		int nx0 = x0 + 4, nx1 = x0 + 14, nz0 = z0 + 1, nz1 = z0 + 13;
		int wallTop = 9;
		for (int x = nx0; x <= nx1; x++)
			for (int z = nz0; z <= nz1; z++) {
				boolean per = x == nx0 || x == nx1 || z == nz0 || z == nz1;
				s.set(x, -1, z, per ? "stone_bricks" : ((x + z) % 2 == 0 ? "polished_andesite" : "stone_bricks"));
				for (int y = 0; y <= wallTop; y++) {
					String st = "air";
					if (per) {
						boolean corner = (x == nx0 || x == nx1) && (z == nz0 || z == nz1);
						st = corner || y == 0 || y == wallTop ? "polished_andesite" : pick(h(x, y, z, 90), 15, "cracked_stone_bricks", 85, "stone_bricks");
						boolean side = (x == nx0 || x == nx1) && !corner;
						if (side && (z - nz0) % 3 == 2 && y >= 2 && y <= 6)
							st = pick(h(x, y, z, 91), 40, "blue_stained_glass_pane", 30, "light_blue_stained_glass_pane", 30, "yellow_stained_glass_pane");
						if (z == nz0 && !corner && Math.abs(x - (nx0 + 5)) <= 1 && y >= 4 && y <= 7) st = "red_stained_glass_pane";
					}
					s.set(x, y, z, st);
				}
			}
		// 버팀벽
		for (int z = nz0 + 1; z <= nz1 - 1; z += 3)
			for (int bx : new int[]{nx0 - 1, nx1 + 1}) {
				for (int y = 0; y <= 5; y++) s.set(bx, y, z, "stone_bricks");
				s.set(bx, 6, z, stairs("stone_brick_stairs", bx < nx0 ? "east" : "west", false));
			}
		House.roof(s, nx0, nx1, nz0, nz1, wallTop + 1, House.ROOFS[0], "stone_bricks", 0);
		// 의자 + 제단
		for (int z = nz0 + 4; z <= nz1 - 2; z += 2)
			for (int x = nx0 + 1; x <= nx1 - 1; x++)
				if (x != nx0 + 5) s.set(x, 0, z, stairs("spruce_stairs", "south", false));
		for (int x = nx0 + 4; x <= nx0 + 6; x++) s.set(x, 0, nz0 + 2, "quartz_block");
		s.set(nx0 + 4, 1, nz0 + 2, "candle[candles=3,lit=true]");
		s.set(nx0 + 6, 1, nz0 + 2, "candle[candles=3,lit=true]");
		s.set(nx0 + 5, 1, nz0 + 2, "gold_block");
		for (int z = nz0 + 3; z <= nz1 - 1; z += 4) s.set(nx0 + 5, wallTop, z, "lantern[hanging=true]");

		// 종탑 (5x5), 신랑 남쪽 끝에 붙음
		int tx0 = nx0 + 3, tx1 = nx0 + 7, tz0 = nz1, tz1 = nz1 + 4;
		int towerTop = 22;
		for (int x = tx0; x <= tx1; x++)
			for (int z = tz0; z <= tz1; z++) {
				boolean per = x == tx0 || x == tx1 || z == tz0 || z == tz1;
				boolean corner = (x == tx0 || x == tx1) && (z == tz0 || z == tz1);
				s.set(x, -1, z, "polished_andesite");
				for (int y = 0; y <= towerTop; y++) {
					String st = "air";
					if (per || y == 16 || y == towerTop) {
						st = corner ? ((y / 2) % 2 == 0 ? "polished_andesite" : "stone_bricks") : "stone_bricks";
						if (y == 16 && !per) st = "spruce_planks";
						if (!corner && per && y >= 17 && y <= 20 && (x == tx0 + 2 || z == tz0 + 2)) st = "air"; // 종루 창
						if (!corner && per && y >= 8 && y <= 10 && (x == tx0 + 2 || z == tz0 + 2) && z != tz0) st = "glass_pane";
					}
					s.set(x, y, z, st);
				}
			}
		// 출입구: 종탑 남쪽 → 종탑 안 → 신랑
		for (int y = 0; y <= 2; y++) {
			s.set(tx0 + 2, y, tz1, "air");
			s.set(tx0 + 2, y, tz0, "air");
		}
		s.set(tx0 + 2, 0, tz1, "dark_oak_door[facing=north,half=lower,hinge=left,open=false]");
		s.set(tx0 + 2, 1, tz1, "dark_oak_door[facing=north,half=upper,hinge=left,open=false]");
		s.set(tx0 + 2, 19, tz0 + 2, "bell[attachment=ceiling,facing=north]");
		s.set(tx0 + 2, 20, tz0 + 2, "dark_oak_fence");
		s.set(tx0 + 2, 21, tz0 + 2, "dark_oak_planks");
		// 첨탑
		int y = towerTop + 1;
		ring(tx0, tz0, 5, y, "deepslate_tile_stairs");
		fill(tx0 + 1, tz0 + 1, 3, y, "deepslate_tiles");
		for (int k = 1; k <= 3; k++) fill(tx0 + 1, tz0 + 1, 3, y + k, "deepslate_tiles");
		ring(tx0 + 1, tz0 + 1, 3, y + 4, "deepslate_tile_stairs");
		for (int k = 4; k <= 8; k++) s.set(tx0 + 2, y + k, tz0 + 2, "deepslate_tiles");
		s.set(tx0 + 2, y + 9, tz0 + 2, "deepslate_tile_wall");
		s.set(tx0 + 2, y + 10, tz0 + 2, "lightning_rod");
		// 교회 앞 나무
		Trees.oak(s, x0 + 1, z0 + 16, 92);
		Trees.oak(s, x0 + 17, z0 + 16, 93);
	}

	private void fill(int x0, int z0, int n, int y, String st) {
		for (int x = 0; x < n; x++)
			for (int z = 0; z < n; z++) s.set(x0 + x, y, z0 + z, st);
	}

	/** n×n 테두리에 안쪽을 보는 계단 */
	private void ring(int x0, int z0, int n, int y, String stair) {
		for (int x = 0; x < n; x++)
			for (int z = 0; z < n; z++) {
				boolean per = x == 0 || z == 0 || x == n - 1 || z == n - 1;
				if (!per) continue;
				String face;
				if (z == 0) face = "south";
				else if (z == n - 1) face = "north";
				else if (x == 0) face = "east";
				else face = "west";
				s.set(x0 + x, y, z0 + z, stairs(stair, face, false));
			}
	}
}
