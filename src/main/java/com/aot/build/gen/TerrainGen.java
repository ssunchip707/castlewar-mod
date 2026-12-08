package com.aot.build.gen;

import static com.aot.build.gen.Gen.*;

/** 바닥 평탄화 + 구역별 지면 (마을 잔디, 성 밖 평원, 숲 바닥, 숲길) */
final class TerrainGen {
	private final MapPlan p;
	private final Sink s;

	TerrainGen(MapPlan p, Sink s) {
		this.p = p;
		this.s = s;
	}

	void tile(int x0, int z0, int size) {
		for (int x = x0; x < x0 + size; x++) {
			for (int z = z0; z < z0 + size; z++) {
				if (Math.abs(x) > p.F || Math.abs(z) > p.F) continue;
				column(x, z);
			}
		}
	}

	private void column(int x, int z) {
		s.clear(x, z, 0, MapPlan.CLEAR_TOP);
		for (int y = -5; y <= -2; y++) s.set(x, y, z, y == -5 ? "stone" : "dirt");
		double d = dist(x, z);

		if (d < p.innerFace()) {
			// 마을 바닥: 잔디 (도로/건물은 TownGen 이 덮어씀)
			s.set(x, -1, z, "grass_block");
			return;
		}
		if (d <= p.outerFace() + 4) {
			s.set(x, -1, z, "grass_block");
			return;
		}
		if (p.isSouthRoad(x, z)) {
			int r = h(x, z, 11);
			String road = Math.abs(x) == 3 ? pick(r, 50, "coarse_dirt", 30, "grass_block", 20, "gravel")
					: pick(r, 70, "dirt_path", 15, "coarse_dirt", 15, "gravel");
			s.set(x, -1, z, road);
			return;
		}

		double forest = (d - p.forestStart()) / 12.0; // 0 미만 = 평원, 1 이상 = 숲
		int r = h(x, z, 1);
		if (forest < 0 || h(x, z, 2) / 100.0 > forest) {
			plains(x, z);
		} else {
			forestFloor(x, z, r);
		}
	}

	private void plains(int x, int z) {
		int r = h(x, z, 3);
		s.set(x, -1, z, r < 3 ? "coarse_dirt" : "grass_block");
		int pl = h(x, z, 4);
		if (pl < 22) s.set(x, 0, z, "short_grass");
		else if (pl < 25) tall(x, z, "tall_grass");
		else if (pl < 27) s.set(x, 0, z, pick(h(x, z, 5), 35, "dandelion", 30, "poppy", 20, "oxeye_daisy", 15, "cornflower"));
	}

	private void forestFloor(int x, int z, int r) {
		// 큰 얼룩 무늬가 나도록 4칸 단위 난수와 섞는다
		int patch = h(x >> 2, z >> 2, 6);
		String ground;
		if (patch < 15) ground = pick(r, 70, "podzol", 30, "coarse_dirt");
		else if (patch < 25) ground = pick(r, 75, "moss_block", 25, "grass_block");
		else ground = pick(r, 90, "grass_block", 6, "coarse_dirt", 4, "podzol");
		s.set(x, -1, z, ground);

		int pl = h(x, z, 7);
		if (ground.equals("moss_block")) {
			if (pl < 30) s.set(x, 0, z, "moss_carpet");
			return;
		}
		if (pl < 26) s.set(x, 0, z, "short_grass");
		else if (pl < 37) s.set(x, 0, z, "fern");
		else if (pl < 40) tall(x, z, "large_fern");
		else if (pl < 41) s.set(x, 0, z, pick(h(x, z, 8), 50, "brown_mushroom", 50, "red_mushroom"));
		else if (pl < 42) s.set(x, 0, z, "lily_of_the_valley");
		else if (pl == 42 && h(x, z, 9) < 40) s.set(x, 0, z, "sweet_berry_bush[age=3]");
	}

	private void tall(int x, int z, String block) {
		s.set(x, 0, z, block + "[half=lower]");
		s.set(x, 1, z, block + "[half=upper]");
	}
}
