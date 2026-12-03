package com.castlewar.shop;

import com.castlewar.game.Coins;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.AxeItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.PickaxeItem;
import net.minecraft.item.SwordItem;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;

/** 상점 "강화" 탭: 손에 든 아이템에 인챈트를 확률로 붙인다. 실패하면 아이템이 부서질 수 있다. */
public class Upgrades {
	public enum Kind {
		EFFICIENCY("효율", Enchantments.EFFICIENCY, Items.GOLDEN_PICKAXE, "곡괭이",
				new int[]{90, 40, 25, 10, 5}, new int[]{15, 30, 60, 100, 150}, new boolean[]{false, true, true, true, true}),
		FORTUNE("행운", Enchantments.FORTUNE, Items.EMERALD, "곡괭이",
				new int[]{90, 40, 25, 10, 5}, new int[]{15, 30, 60, 100, 150}, new boolean[]{false, true, true, true, true}),
		PROTECTION("보호", Enchantments.PROTECTION, Items.IRON_CHESTPLATE, "갑옷 (투구/흉갑/레깅스/부츠)",
				new int[]{80, 70, 50, 20, 5}, new int[]{40, 60, 85, 110, 180}, new boolean[]{true, true, true, true, true}),
		SHARPNESS("날카", Enchantments.SHARPNESS, Items.IRON_SWORD, "검 / 도끼",
				new int[]{90, 65, 25, 10, 5}, new int[]{50, 60, 85, 100, 150}, new boolean[]{true, true, true, true, true});

		public final String korean;
		public final RegistryKey<Enchantment> key;
		public final Item icon;
		public final String target;
		final int[] chance;
		final int[] price;
		final boolean[] breaks;

		Kind(String korean, RegistryKey<Enchantment> key, Item icon, String target, int[] chance, int[] price, boolean[] breaks) {
			this.korean = korean;
			this.key = key;
			this.icon = icon;
			this.target = target;
			this.chance = chance;
			this.price = price;
			this.breaks = breaks;
		}

		public boolean accepts(ItemStack stack) {
			if (stack.isEmpty()) return false;
			Item it = stack.getItem();
			return switch (this) {
				case EFFICIENCY, FORTUNE -> it instanceof PickaxeItem;
				case PROTECTION -> it instanceof ArmorItem;
				case SHARPNESS -> it instanceof SwordItem || it instanceof AxeItem;
			};
		}

		public int chance(int level) {
			return chance[level - 1];
		}

		public int price(int level) {
			return price[level - 1];
		}

		public boolean breaksOnFail(int level) {
			return breaks[level - 1];
		}
	}

	public static final int MAX = 5;

	public static RegistryEntry<Enchantment> entry(ServerPlayerEntity player, Kind kind) {
		return player.getWorld().getRegistryManager().get(RegistryKeys.ENCHANTMENT).getEntry(kind.key).orElse(null);
	}

	public static int level(ServerPlayerEntity player, Kind kind, ItemStack stack) {
		RegistryEntry<Enchantment> e = entry(player, kind);
		return e == null ? 0 : EnchantmentHelper.getLevel(e, stack);
	}

	/** 강화 시도. 결과 메시지를 플레이어에게 보낸다. */
	public static void tryUpgrade(ServerPlayerEntity player, Kind kind) {
		ItemStack stack = player.getMainHandStack();
		if (!kind.accepts(stack)) {
			fail(player, kind.korean + " 강화는 " + kind.target + "만 할 수 있어요! 강화할 아이템을 손에 들어주세요.");
			return;
		}
		RegistryEntry<Enchantment> e = entry(player, kind);
		if (e == null) return;
		int cur = EnchantmentHelper.getLevel(e, stack);
		if (cur >= MAX) {
			fail(player, "이미 " + kind.korean + " " + MAX + "단계예요!");
			return;
		}
		int next = cur + 1;
		int price = kind.price(next);
		if (!player.isCreative() && !Coins.spend(player, price)) {
			fail(player, "코인이 부족해요! (필요: " + price + ")");
			return;
		}
		boolean success = player.getRandom().nextInt(100) < kind.chance(next);
		if (success) {
			stack.addEnchantment(e, next);
			player.playSoundToPlayer(SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, SoundCategory.MASTER, 1.0f, 1.0f);
			player.playSoundToPlayer(SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.MASTER, 0.6f, 1.4f);
			player.getServerWorld().spawnParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 1.5, player.getZ(), 60, 0.6, 0.8, 0.6, 0.5);
			player.sendMessage(Text.literal("✨ 강화 성공! " + kind.korean + " " + next + "단계").formatted(Formatting.GREEN, Formatting.BOLD), true);
		} else if (kind.breaksOnFail(next)) {
			String name = stack.getName().getString();
			player.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
			player.playSoundToPlayer(SoundEvents.ENTITY_ITEM_BREAK, SoundCategory.MASTER, 1.0f, 0.8f);
			player.getServerWorld().spawnParticles(ParticleTypes.SMOKE, player.getX(), player.getY() + 1.2, player.getZ(), 30, 0.4, 0.4, 0.4, 0.05);
			player.sendMessage(Text.literal("💥 강화 실패... " + name + "이(가) 부서졌어요!").formatted(Formatting.RED, Formatting.BOLD), true);
		} else {
			player.playSoundToPlayer(SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.MASTER, 0.6f, 1.2f);
			player.sendMessage(Text.literal("강화 실패! (아이템은 그대로예요)").formatted(Formatting.YELLOW), true);
		}
	}

	private static void fail(ServerPlayerEntity player, String msg) {
		player.playSoundToPlayer(SoundEvents.ENTITY_VILLAGER_NO, SoundCategory.MASTER, 0.7f, 1.0f);
		player.sendMessage(Text.literal(msg).formatted(Formatting.RED), true);
	}
}
