package com.aot.build.gen;

/**
 * 맵 생성기가 블럭을 놓는 곳. 좌표는 맵 중심 기준 로컬 좌표 (y=0 이 지면 바로 위 첫 칸).
 * 블럭은 "minecraft:stone_bricks" 또는 "spruce_stairs[facing=north,half=top]" 같은 문자열.
 * 마인크래프트 없이도 테스트할 수 있게 일부러 MC 클래스에 의존하지 않는다.
 */
public interface Sink {
	void set(int x, int y, int z, String state);

	/** 현재 놓인 블럭 id (속성 제외, 네임스페이스 없이). 비어 있으면 "air". */
	String get(int x, int y, int z);

	default void clear(int x, int z, int y0, int y1) {
		for (int y = y0; y <= y1; y++) set(x, y, z, "air");
	}
}
