package com.castlewar.item;

import com.castlewar.game.CwConfig;
import com.castlewar.game.GameManager;
import com.castlewar.game.MobKind;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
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
		if (!world.isClient() && user instanceof ServerPlayerEntity sp) {
			GameManager.openSummon(sp, kind);
		}
		return TypedActionResult.success(stack, world.isClient());
	}

	@Override
	public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
		CwConfig.MobStats s = CwConfig.get().stats(kind);
		tooltip.add(Text.literal(kind.description()).formatted(Formatting.GRAY));
		tooltip.add(Text.literal("체력 " + s.hp + " / 공격력 " + com.castlewar.game.CwConfig.num(s.atk)).formatted(Formatting.RED));
		tooltip.add(Text.literal("우클릭: 하늘 시점으로 소환").formatted(Formatting.YELLOW));
	}
}
