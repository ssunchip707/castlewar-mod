package com.castlewar.block;

import com.castlewar.game.CwConfig;
import com.castlewar.registry.CwBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/** 캐면 55% 조약돌, 20% 철, 15% 금, 10% 다이아몬드가 나오는 특수 돌. */
public class OreStoneBlock extends Block {
	public OreStoneBlock(Settings settings) {
		super(settings);
	}

	public static ItemStack roll(Random random) {
		int r = random.nextInt(100);
		if (r < 55) return new ItemStack(Items.COBBLESTONE);
		if (r < 75) return new ItemStack(Items.IRON_INGOT);
		if (r < 90) return new ItemStack(Items.GOLD_INGOT);
		return new ItemStack(Items.DIAMOND);
	}

	@Override
	public void afterBreak(World world, PlayerEntity player, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity, ItemStack tool) {
		if (!(world instanceof ServerWorld sw)) return;
		Block.dropStack(world, pos, roll(sw.getRandom()));
		int secs = CwConfig.get().oreRespawnSeconds;
		if (secs > 0) {
			world.setBlockState(pos, CwBlocks.DEPLETED_ORE.getDefaultState());
			world.scheduleBlockTick(pos, CwBlocks.DEPLETED_ORE, secs * 20);
		}
	}
}
