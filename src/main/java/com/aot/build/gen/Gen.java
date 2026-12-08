package com.aot.build.gen;

/** 생성기 공용 도우미: 위치 고정 난수, 방향, 블럭 문자열 만들기. */
public final class Gen {
	private Gen() {}

	/** 위치마다 고정된 0..99 난수 (다시 지어도 같은 무늬). */
	public static int h(int x, int y, int z, int salt) {
		long v = x * 0x9E3779B97F4A7C15L + y * 0xC2B2AE3D27D4EB4FL + z * 0x165667B19E3779F9L + salt * 0x27D4EB2F165667C5L;
		v ^= (v >>> 31);
		v *= 0x94D049BB133111EBL;
		v ^= (v >>> 29);
		return (int) Math.floorMod(v, 100L);
	}

	public static int h(int x, int z, int salt) {
		return h(x, 0, z, salt);
	}

	/** 0..1 실수 난수 */
	public static double f(int x, int z, int salt) {
		long v = x * 0x9E3779B97F4A7C15L + z * 0xC2B2AE3D27D4EB4FL + salt * 0x165667B19E3779F9L;
		v ^= (v >>> 33);
		v *= 0xFF51AFD7ED558CCDL;
		v ^= (v >>> 33);
		v *= 0xC4CEB9FE1A85EC53L;
		v ^= (v >>> 33);
		return (v >>> 11) * 0x1.0p-53;
	}

	public static String pick(int roll, Object... weightsAndBlocks) {
		int acc = 0;
		for (int i = 0; i < weightsAndBlocks.length; i += 2) {
			acc += (Integer) weightsAndBlocks[i];
			if (roll < acc) return (String) weightsAndBlocks[i + 1];
		}
		return (String) weightsAndBlocks[weightsAndBlocks.length - 1];
	}

	/** 벡터(dx,dz)와 가장 가까운 수평 방향 이름 */
	public static String dir(double dx, double dz) {
		if (Math.abs(dx) > Math.abs(dz)) return dx > 0 ? "east" : "west";
		return dz > 0 ? "south" : "north";
	}

	public static char axis(double dx, double dz) {
		return Math.abs(dx) > Math.abs(dz) ? 'x' : 'z';
	}

	public static String opposite(String d) {
		return switch (d) {
			case "north" -> "south";
			case "south" -> "north";
			case "east" -> "west";
			default -> "east";
		};
	}

	public static int dx(String d) {
		return d.equals("east") ? 1 : d.equals("west") ? -1 : 0;
	}

	public static int dz(String d) {
		return d.equals("south") ? 1 : d.equals("north") ? -1 : 0;
	}

	/** 시계방향으로 90도 돌린 방향 (north→east→south→west) */
	public static String cw(String d) {
		return switch (d) {
			case "north" -> "east";
			case "east" -> "south";
			case "south" -> "west";
			default -> "north";
		};
	}

	public static String stairs(String block, String facing, boolean top) {
		return block + "[facing=" + facing + ",half=" + (top ? "top" : "bottom") + "]";
	}

	public static String slab(String block, boolean top) {
		return block + "[type=" + (top ? "top" : "bottom") + "]";
	}

	public static String log(String block, char axis) {
		return block + "[axis=" + axis + "]";
	}

	public static String leaves(String block) {
		return block + "[persistent=true]";
	}

	public static String facing(String block, String facing) {
		return block + "[facing=" + facing + "]";
	}

	public static double dist(double x, double z) {
		return Math.sqrt(x * x + z * z);
	}
}
