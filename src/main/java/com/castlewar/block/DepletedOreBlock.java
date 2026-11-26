package com.castlewar.block;

import com.castlewar.registry.CwBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;

/** 캐고 난 뒤 잠시 남는 블럭. 시간이 지나면 다시 특수 돌로 돌아온다. */
public class DepletedOreBlock extends Block {
	public DepletedOreBlock(Settings settings) {
		super(settings);
	}

	@Override
	protected void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
		world.setBlockState(pos, CwBlocks.ORE_STONE.getDefaultState());
		world.spawnParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 6, 0.3, 0.1, 0.3, 0.0);
	}
}
