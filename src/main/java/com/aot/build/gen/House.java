package com.aot.build.gen;

import static com.aot.build.gen.Gen.*;

/**
 * 반목조(하프팀버) 집. 1층은 돌, 위층은 나무 뼈대 + 흰 회벽, 앞뒤로 한 칸씩 튀어나온 위층, 가파른 박공지붕.
 * (x0,z0) = 1층 바닥 북서쪽 모서리, w = x 길이, d = z 길이, front = 문이 있는 쪽.
 */
final class House {
	enum Style { TIMBER, STONE, BARN }

	static final String[][] ROOFS = {
			{"deepslate_tile_stairs", "deepslate_tile_slab", "deepslate_tiles"},
			{"brick_stairs", "brick_slab", "bricks"},
			{"spruce_stairs", "spruce_slab", "spruce_planks"},
			{"dark_oak_stairs", "dark_oak_slab", "dark_oak_planks"},
			{"mud_brick_stairs", "mud_brick_slab", "mud_bricks"},
			{"polished_granite_stairs", "polished_granite_slab", "polished_granite"},
	};
	static final String[] INFILL = {"white_terracotta", "calcite", "birch_planks", "smooth_sandstone", "white_terracotta"};
	static final String[] FRAME = {"dark_oak_log", "spruce_log", "dark_oak_log", "stripped_dark_oak_log"};

	private final Sink s;
	int x0, z0, w, d, floors;
	String front;
	Style style = Style.TIMBER;
	String frame, infill, ground1, ground2;
	String[] roof;
	boolean braces, chimney;
	int seed;

	House(Sink s, int x0, int z0, int w, int d, String front, int floors, int seed) {
		this.s = s;
		this.x0 = x0;
		this.z0 = z0;
		this.w = w;
		this.d = d;
		this.front = front;
		this.floors = floors;
		this.seed = seed;
		int r = h(x0, z0, seed);
		frame = FRAME[r % FRAME.length];
		infill = INFILL[(r / 4) % INFILL.length];
		roof = ROOFS[h(x0, z0, seed + 1) % ROOFS.length];
		braces = h(x0, z0, seed + 2) < 60;
		chimney = h(x0, z0, seed + 3) < 65;
		ground1 = h(x0, z0, seed + 4) < 50 ? "stone_bricks" : "cobblestone";
		ground2 = "mossy_cobblestone";
	}

	House style(Style st) {
		this.style = st;
		if (st == Style.STONE) {
			roof = ROOFS[0];
			frame = "stone_bricks";
			infill = "stone_bricks";
		}
		if (st == Style.BARN) {
			roof = ROOFS[h(x0, z0, seed + 5) % 2 == 0 ? 3 : 2];
			frame = "stripped_spruce_log";
			infill = "spruce_planks";
			floors = 1;
			chimney = false;
		}
		return this;
	}

	private boolean frontNS() {
		return front.equals("north") || front.equals("south");
	}

	void build() {
		boolean ovZ = frontNS() && style != Style.BARN;
		boolean ovX = !frontNS() && style != Style.BARN;
		int ux0 = x0 - (ovX ? 1 : 0), ux1 = x0 + w - 1 + (ovX ? 1 : 0);
		int uz0 = z0 - (ovZ ? 1 : 0), uz1 = z0 + d - 1 + (ovZ ? 1 : 0);

		// 1층 바닥
		for (int x = x0; x < x0 + w; x++)
			for (int z = z0; z < z0 + d; z++) {
				boolean per = x == x0 || x == x0 + w - 1 || z == z0 || z == z0 + d - 1;
				s.set(x, -1, z, per ? "cobblestone" : (style == Style.BARN ? "coarse_dirt" : "spruce_planks"));
			}

		for (int k = 0; k < floors; k++) {
			int fx0 = k == 0 ? x0 : ux0, fx1 = k == 0 ? x0 + w - 1 : ux1;
			int fz0 = k == 0 ? z0 : uz0, fz1 = k == 0 ? z0 + d - 1 : uz1;
			storey(k, fx0, fx1, fz0, fz1);
		}
		// 위층 받침 (까치발)
		if (floors > 1) corbels(ux0, ux1, uz0, uz1, ovZ);

		int top = 4 * floors;
		// 다락 바닥 + 맨 위 들보
		for (int x = ux0; x <= ux1; x++)
			for (int z = uz0; z <= uz1; z++) {
				boolean per = x == ux0 || x == ux1 || z == uz0 || z == uz1;
				if (floors == 1) per = x == x0 || x == x0 + w - 1 || z == z0 || z == z0 + d - 1;
				if (floors == 1 && (x < x0 || x >= x0 + w || z < z0 || z >= z0 + d)) continue;
				s.set(x, top, z, per ? beam(x, z, ux0, ux1, uz0, uz1) : "spruce_planks");
			}
		int rx0 = floors == 1 ? x0 : ux0, rx1 = floors == 1 ? x0 + w - 1 : ux1;
		int rz0 = floors == 1 ? z0 : uz0, rz1 = floors == 1 ? z0 + d - 1 : uz1;
		roof(s, rx0, rx1, rz0, rz1, top + 1, roof, gable(), h(x0, z0, seed + 9));
		door();
		interior();
		if (chimney) chimney(rx0, rx1, rz0, rz1, top);
	}

	private String gable() {
		return style == Style.STONE ? "stone_bricks" : infill;
	}

	private String beam(int x, int z, int fx0, int fx1, int fz0, int fz1) {
		if (style == Style.STONE) return "polished_andesite";
		boolean ns = z == fz0 || z == fz1;
		boolean corner = (x == fx0 || x == fx1) && ns;
		if (corner) return log(frame, 'y');
		return log(frame, ns ? 'x' : 'z');
	}

	private void storey(int k, int fx0, int fx1, int fz0, int fz1) {
		int base = 4 * k;
		boolean stoneLevel = (k == 0 && style == Style.TIMBER) || style == Style.STONE;
		for (int x = fx0; x <= fx1; x++) {
			for (int z = fz0; z <= fz1; z++) {
				boolean ns = z == fz0 || z == fz1, ew = x == fx0 || x == fx1;
				boolean per = ns || ew;
				for (int y = base; y <= base + 3; y++) {
					if (!per) {
						s.set(x, y, z, (k > 0 && y == base) ? "spruce_planks" : "air");
						continue;
					}
					int along = ns ? x - fx0 : z - fz0;
					int len = ns ? fx1 - fx0 : fz1 - fz0;
					boolean corner = ns && ew;
					String out = z == fz0 ? "north" : z == fz1 ? "south" : x == fx0 ? "west" : "east";
					String st;
					if (stoneLevel) {
						if (corner) st = style == Style.STONE ? "polished_andesite" : "stone_bricks";
						else if (style == Style.STONE && y == base + 3) st = "polished_andesite";
						else st = pick(h(x, y, z, seed + 7), 25, ground2, 75, ground1);
						if (style == Style.STONE) st = corner ? st : (y == base + 3 ? st : pick(h(x, y, z, seed + 8), 15, "cracked_stone_bricks", 85, "stone_bricks"));
						boolean win = !corner && along % 3 == 2 && along < len - 1 && (y == base + 1 || y == base + 2);
						if (win) {
							st = "glass_pane";
							shutters(x, y, z, out, ns);
						}
					} else {
						boolean post = corner || along % 3 == 0 || along == len;
						if (y == base || y == base + 3) st = corner ? log(frame, 'y') : log(frame, ns ? 'x' : 'z');
						else if (post) st = log(frame, 'y');
						else {
							int panel = along / 3;
							boolean win = h(fx0 + (ns ? panel : 0), base, fz0 + (ns ? 0 : panel), seed + 11 + (ns ? (z == fz0 ? 1 : 2) : (x == fx0 ? 3 : 4))) < 60;
							if (style == Style.BARN) win = false;
							if (win) st = "glass_pane";
							else if (braces && style != Style.BARN && ((along % 3 == 1 && y == base + 1) || (along % 3 == 2 && y == base + 2)))
								st = log("stripped_" + frame.replace("stripped_", ""), 'y');
							else st = infill;
						}
					}
					s.set(x, y, z, st);
				}
			}
		}
	}

	private void shutters(int x, int y, int z, String out, boolean ns) {
		int ox = dx(out), oz = dz(out);
		String t = "spruce_trapdoor[facing=" + out + ",open=true,half=bottom]";
		if (ns) {
			s.set(x - 1 + ox, y, z + oz, t);
			s.set(x + 1 + ox, y, z + oz, t);
		} else {
			s.set(x + ox, y, z - 1 + oz, t);
			s.set(x + ox, y, z + 1 + oz, t);
		}
	}

	private void corbels(int ux0, int ux1, int uz0, int uz1, boolean ovZ) {
		String wood = frame.contains("spruce") ? "spruce_stairs" : "dark_oak_stairs";
		if (style == Style.STONE) wood = "stone_brick_stairs";
		if (ovZ) {
			for (int x = ux0; x <= ux1; x += 2) {
				s.set(x, 3, uz0, stairs(wood, "south", true));
				s.set(x, 3, uz1, stairs(wood, "north", true));
			}
		} else {
			for (int z = uz0; z <= uz1; z += 2) {
				s.set(ux0, 3, z, stairs(wood, "east", true));
				s.set(ux1, 3, z, stairs(wood, "west", true));
			}
		}
	}

	/** 박공지붕. 용마루는 긴 쪽 방향. y0 = 첫 처마 줄 높이. */
	static void roof(Sink s, int x0, int x1, int z0, int z1, int y0, String[] mat, String gable, int variant) {
		boolean ridgeX = (x1 - x0) >= (z1 - z0);
		int across0 = ridgeX ? z0 : x0, across1 = ridgeX ? z1 : x1;
		int along0 = ridgeX ? x0 : z0, along1 = ridgeX ? x1 : z1;
		int S = across1 - across0 + 1;
		String loSide = ridgeX ? "south" : "east"; // 낮은 쪽(across0)에서 용마루를 보는 방향
		String hiSide = opposite(loSide);
		for (int k = 0; ; k++) {
			int a1 = across0 - 1 + k, a2 = across1 + 1 - k;
			int y = y0 + k;
			if (a1 > a2) break;
			for (int al = along0 - 1; al <= along1 + 1; al++) {
				if (a1 == a2) {
					put(s, ridgeX, al, y, a1, mat[2]);
				} else {
					put(s, ridgeX, al, y, a1, stairs(mat[0], loSide, false));
					put(s, ridgeX, al, y, a2, stairs(mat[0], hiSide, false));
					if (a1 + 1 == a2) {
						put(s, ridgeX, al, y + 1, a1, slab(mat[1], false));
						put(s, ridgeX, al, y + 1, a2, slab(mat[1], false));
					}
				}
			}
			// 박공벽
			for (int a = a1 + 1; a < a2; a++) {
				put(s, ridgeX, along0, y, a, gable);
				put(s, ridgeX, along1, y, a, gable);
			}
			// 박공 둥근 창
			if (k == 1 && S >= 7 && variant < 50) {
				int mid = (across0 + across1) / 2;
				put(s, ridgeX, along0, y + 1, mid, "glass_pane");
				put(s, ridgeX, along1, y + 1, mid, "glass_pane");
			}
		}
	}

	private static void put(Sink s, boolean ridgeX, int along, int y, int across, String st) {
		if (ridgeX) s.set(along, y, across, st);
		else s.set(across, y, along, st);
	}

	private void door() {
		int mx = x0 + w / 2, mz = z0 + d / 2;
		int dxp, dzp;
		switch (front) {
			case "north" -> { dxp = mx; dzp = z0; }
			case "south" -> { dxp = mx; dzp = z0 + d - 1; }
			case "west" -> { dxp = x0; dzp = mz; }
			default -> { dxp = x0 + w - 1; dzp = mz; }
		}
		String door = style == Style.STONE ? "dark_oak_door" : "spruce_door";
		if (style == Style.BARN) {
			for (int t = -1; t <= 1; t++)
				for (int y = 0; y <= 2; y++)
					s.set(dxp + (frontNS() ? t : 0), y, dzp + (frontNS() ? 0 : t), "air");
			return;
		}
		String in = opposite(front);
		s.set(dxp, 0, dzp, door + "[facing=" + in + ",half=lower,hinge=left,open=false]");
		s.set(dxp, 1, dzp, door + "[facing=" + in + ",half=upper,hinge=left,open=false]");
		int ox = dx(front), oz = dz(front);
		int sx = frontNS() ? 1 : 0, sz = frontNS() ? 0 : 1;
		s.set(dxp + sx + ox, 2, dzp + sz + oz, facing("wall_torch", front));
		s.set(dxp + ox, -1, dzp + oz, "cobblestone");
		if (h(x0, z0, seed + 20) < 50) s.set(dxp - sx + ox * 1, 0, dzp - sz + oz, "flower_pot");
	}

	private void interior() {
		if (style == Style.BARN) {
			for (int i = 0; i < 4; i++) {
				int x = x0 + 1 + h(x0, z0, seed + 30 + i) % Math.max(1, w - 2);
				int z = z0 + 1 + h(x0, z0, seed + 40 + i) % Math.max(1, d - 2);
				s.set(x, 0, z, "hay_block[axis=y]");
			}
			return;
		}
		int cx = x0 + w / 2, cz = z0 + d / 2;
		for (int k = 0; k < floors; k++) {
			int base = 4 * k;
			s.set(cx, base + 3, cz, "lantern[hanging=true]");
			// 구석 가구
			String[] stuff = k == 0 ? new String[]{"crafting_table", "barrel[facing=up]", "furnace[facing=south]", "bookshelf"}
					: new String[]{"bookshelf", "barrel[facing=up]", "chest[facing=south]", "composter"};
			int[][] corners = {{x0 + 1, z0 + 1}, {x0 + w - 2, z0 + 1}, {x0 + 1, z0 + d - 2}, {x0 + w - 2, z0 + d - 2}};
			for (int i = 0; i < 4; i++) {
				if (h(x0, z0, seed + 50 + i + k * 4) < 55) s.set(corners[i][0], base + (k > 0 ? 1 : 0), corners[i][1], stuff[i]);
			}
			if (k > 0) {
				int bx = x0 + 1, bz = z0 + d / 2;
				String color = new String[]{"red", "blue", "white", "green", "brown"}[h(x0, z0, seed + 60) % 5];
				s.set(bx, base + 1, bz, color + "_bed[facing=north,part=foot]");
				s.set(bx, base + 1, bz - 1, color + "_bed[facing=north,part=head]");
			}
		}
	}

	private void chimney(int rx0, int rx1, int rz0, int rz1, int top) {
		boolean ridgeX = (rx1 - rx0) >= (rz1 - rz0);
		int cx, cz;
		if (ridgeX) {
			cx = x0 + 1;
			cz = z0 + d / 2 + 1;
		} else {
			cx = x0 + w / 2 + 1;
			cz = z0 + 1;
		}
		int S = ridgeX ? (rz1 - rz0 + 1) : (rx1 - rx0 + 1);
		int peak = top + 1 + (S + 1) / 2 + 1;
		for (int y = 0; y <= peak; y++) s.set(cx, y, cz, y == 0 ? "furnace[facing=" + (ridgeX ? "east" : "south") + "]" : "bricks");
		s.set(cx, peak + 1, cz, "campfire[lit=true,signal_fire=false]");
	}
}
