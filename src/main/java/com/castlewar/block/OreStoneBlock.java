package com.castlewar.block;

import com.castlewar.game.CwConfig;
import com.castlewar.registry.CwBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/** 캐면 70% 조약돌, 15% 철, 10% 금, 5% 다이아몬드가 나오는 특수 돌. 행운이 붙은 곡괭이면 광물이 더 나온다. */
public class OreStoneBlock extends Block {
	public OreStoneBlock(Settings settings) {
		super(settings);
	}

	public static ItemStack roll(Random random) {
		int r = random.nextInt(100);
		if (r < 70) return new ItemStack(Items.COBBLESTONE);
		if (r < 85) return new ItemStack(Items.IRON_INGOT);
		if (r < 95) return new ItemStack(Items.GOLD_INGOT);
		return new ItemStack(Items.DIAMOND);
	}

	@Override
	public void afterBreak(World world, PlayerEntity player, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity, ItemStack tool) {
		if (!(world instanceof ServerWorld sw)) return;
		ItemStack drop = roll(sw.getRandom());
		if (!drop.isOf(Items.COBBLESTONE)) {
			int fortune = world.getRegistryManager().get(RegistryKeys.ENCHANTMENT).getEntry(Enchantments.FORTUNE)
					.map(e -> EnchantmentHelper.getLevel(e, tool)).orElse(0);
			if (fortune > 0) {
				// 바닐라 광석과 같은 행운 공식
				int bonus = Math.max(0, sw.getRandom().nextInt(fortune + 2) - 1);
				drop.setCount(1 + bonus);
			}
		}
		Block.dropStack(world, pos, drop);
		int secs = CwConfig.get().oreRespawnSeconds;
		if (secs > 0) {
			world.setBlockState(pos, CwBlocks.DEPLETED_ORE.getDefaultState());
			world.scheduleBlockTick(pos, CwBlocks.DEPLETED_ORE, secs * 20);
		}
	}
}
