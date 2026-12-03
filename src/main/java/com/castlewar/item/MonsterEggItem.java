package com.castlewar.item;

import com.castlewar.game.CwConfig;
import com.castlewar.game.GameManager;
import com.castlewar.game.MobKind;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

import java.util.List;

/** 우클릭하면 하늘 시점으로 바뀌어 상대 성 주변에 몬스터를 소환하는 알. */
public class MonsterEggItem extends Item {
	public final MobKind kind;

	public MonsterEggItem(MobKind kind, Settings settings) {
		super(settings);
		this.kind = kind;
	}

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
		ItemStack stack = user.getStackInHand(hand);
		if (kind.defender()) {
			if (!world.isClient()) user.sendMessage(Text.literal("내 성 안의 땅을 우클릭해서 소환하세요!").formatted(Formatting.YELLOW), true);
			return TypedActionResult.pass(stack);
		}
		if (!world.isClient() && user instanceof ServerPlayerEntity sp) {
			GameManager.openSummon(sp, kind);
		}
		return TypedActionResult.success(stack, world.isClient());
	}

	@Override
	public ActionResult useOnBlock(ItemUsageContext ctx) {
		if (!kind.defender()) return ActionResult.PASS;
		if (!ctx.getWorld().isClient() && ctx.getPlayer() instanceof ServerPlayerEntity sp) {
			BlockPos ground = ctx.getSide() == Direction.UP ? ctx.getBlockPos() : ctx.getBlockPos().offset(ctx.getSide()).down();
			GameManager.spawnGuard(sp, ctx.getStack(), kind, ground);
		}
		return ActionResult.success(ctx.getWorld().isClient());
	}

	@Override
	public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
		CwConfig.MobStats s = CwConfig.get().stats(kind);
		tooltip.add(Text.literal(kind.description()).formatted(Formatting.GRAY));
		tooltip.add(Text.literal("체력 " + s.hp + " / 공격력 " + com.castlewar.game.CwConfig.num(s.atk)).formatted(Formatting.RED));
		tooltip.add(Text.literal(kind.defender() ? "내 성 안의 땅을 우클릭해서 소환" : "우클릭: 하늘 시점으로 소환").formatted(Formatting.YELLOW));
	}
}
