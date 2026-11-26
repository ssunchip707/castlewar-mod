package com.castlewar.item;

import com.castlewar.game.GameManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;

import java.util.List;

/** 상점 NPC(또는 포탑 상점 NPC)를 소환하는 스폰알. */
public class ShopEggItem extends Item {
	public final boolean turretShop;

	public ShopEggItem(boolean turretShop, Settings settings) {
		super(settings);
		this.turretShop = turretShop;
	}

	@Override
	public ActionResult useOnBlock(ItemUsageContext context) {
		if (context.getWorld() instanceof ServerWorld sw) {
			BlockPos pos = context.getBlockPos().offset(context.getSide());
			PlayerEntity player = context.getPlayer();
			float yaw = player != null ? player.getYaw() + 180.0f : 0.0f;
			GameManager.spawnShop(sw, pos, yaw, turretShop);
			ItemStack stack = context.getStack();
			if (player == null || !player.getAbilities().creativeMode) stack.decrement(1);
		}
		return ActionResult.success(context.getWorld().isClient());
	}

	@Override
	public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
		tooltip.add(Text.literal(turretShop ? "포탑 스켈레톤 설치/업그레이드 상점" : "광물 판매 / 몬스터 스폰알 구매 상점").formatted(Formatting.GRAY));
		tooltip.add(Text.literal("블럭에 우클릭해서 소환").formatted(Formatting.YELLOW));
	}
}
