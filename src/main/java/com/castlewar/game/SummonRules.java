package com.castlewar.game;

import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** 몬스터 소환 가능 위치 판정 (서버/클라이언트 공용). */
public class SummonRules {
	/**
	 * @param ground 몬스터가 밟고 설 블럭
	 * @param cx,cz  상대 성 중앙
	 */
	public static boolean isValid(World world, BlockPos ground, int cx, int cz, int zone, int outer) {
		int dx = Math.abs(ground.getX() - cx);
		int dz = Math.abs(ground.getZ() - cz);
		if (dx > zone || dz > zone) return false;
		if (dx <= outer && dz <= outer) return false;
		BlockState g = world.getBlockState(ground);
		if (g.isAir() || !g.getFluidState().isEmpty()) return false;
		if (g.getCollisionShape(world, ground).isEmpty()) return false;
		for (int i = 1; i <= 2; i++) {
			BlockPos p = ground.up(i);
			BlockState s = world.getBlockState(p);
			if (!s.getCollisionShape(world, p).isEmpty() || !s.getFluidState().isEmpty()) return false;
		}
		return true;
	}
}
