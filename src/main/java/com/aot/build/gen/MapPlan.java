package com.aot.build.gen;

import java.util.ArrayList;
import java.util.List;

/**
 * 월 마리아 맵 전체 설계.
 * - 중심(0,0)에 원형 성벽 (반지름 R, 높이 H, 두께 10). 성문은 남쪽(+Z).
 * - 성벽 안: 마을 (격자 도로, 광장, 교회, 주둔병단 본부, 시장, 농장)
 * - 성벽 밖: 평원 30칸 → 거대수 숲 (맵 끝까지). 성문에서 남쪽으로 숲길.
 * 블럭 설치는 작은 작업(Runnable) 여러 개로 나눠서 서버가 여러 틱에 걸쳐 실행한다.
 */
public final class MapPlan {
	/** 성벽 중심 반지름 */
	public final int R;
	/** 성벽 높이 (걷는 길 = y H-1 윗면) */
	public final int H = 40;
	/** 맵 정사각형 반 변 */
	public final int F;
	/** 이 높이까지 공기로 비운다 */
	public static final int CLEAR_TOP = 75;
	/** 성문 반폭 (통로 폭 = 2*GATE_HALF+1) */
	public static final int GATE_HALF = 5;

	public MapPlan(int wallRadius) {
		this.R = wallRadius;
		this.F = wallRadius + 130;
	}

	public int outerFace() {
		return R + 5;
	}

	public int innerFace() {
		return R - 5;
	}

	/** 성 밖 숲이 시작되는 거리 */
	public int forestStart() {
		return R + 35;
	}

	/** 성문 밖 앞마당 좌표 (거인이 처음 향하는 곳) */
	public int gateOutsideZ() {
		return R + 16;
	}

	/** 성문에서 남쪽으로 뻗은 숲길 */
	public boolean isSouthRoad(int x, int z) {
		return z > R + 4 && Math.abs(x) <= 3;
	}

	public List<Runnable> jobs(Sink s) {
		List<Runnable> jobs = new ArrayList<>();
		TerrainGen terrain = new TerrainGen(this, s);
		WallGen wall = new WallGen(this, s);
		TownGen town = new TownGen(this, s);
		ForestGen forest = new ForestGen(this, s);

		int tile = 16;
		int lo = Math.floorDiv(-F, tile) * tile;
		for (int tx = lo; tx <= F; tx += tile) {
			for (int tz = lo; tz <= F; tz += tile) {
				final int x0 = tx, z0 = tz;
				jobs.add(() -> terrain.tile(x0, z0, tile));
			}
		}
		town.groundJobs(jobs);
		for (int tx = lo; tx <= F; tx += tile) {
			for (int tz = lo; tz <= F; tz += tile) {
				if (!wall.touches(tx, tz, tile)) continue;
				final int x0 = tx, z0 = tz;
				jobs.add(() -> wall.tile(x0, z0, tile));
			}
		}
		wall.extraJobs(jobs);
		town.lotJobs(jobs);
		forest.jobs(jobs);
		return jobs;
	}
}
