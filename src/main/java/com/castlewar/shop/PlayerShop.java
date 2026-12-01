package com.castlewar.shop;

import com.castlewar.game.CwConfig;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.potion.Potions;

import java.util.List;
import java.util.function.Supplier;

/** 상점 "플레이어" 탭 상품 목록. 가격은 /cw shopprice <id> <값> 으로 조절. */
public class PlayerShop {
	public enum Currency { COIN, EMERALD, COBBLESTONE }

	public record Entry(String id, String korean, int slot, Currency currency, int defaultPrice, Supplier<ItemStack> item) {
		public int price() {
			return CwConfig.get().shopPrice(id, defaultPrice);
		}

		public String priceText() {
			return switch (currency) {
				case COIN -> price() + " 코인";
				case EMERALD -> "에메랄드 " + price() + "개";
				case COBBLESTONE -> "조약돌 " + price() + "개";
			};
		}
	}

	public static final List<Entry> ENTRIES = List.of(
			// 방어구
			new Entry("iron_helmet", "철 투구", 10, Currency.COIN, 15, () -> new ItemStack(Items.IRON_HELMET)),
			new Entry("iron_chestplate", "철 흉갑", 11, Currency.COIN, 25, () -> new ItemStack(Items.IRON_CHESTPLATE)),
			new Entry("iron_leggings", "철 레깅스", 12, Currency.COIN, 20, () -> new ItemStack(Items.IRON_LEGGINGS)),
			new Entry("iron_boots", "철 부츠", 13, Currency.COIN, 12, () -> new ItemStack(Items.IRON_BOOTS)),
			new Entry("shield", "방패", 14, Currency.COIN, 15, () -> new ItemStack(Items.SHIELD)),
			// 무기 / 도구
			new Entry("iron_sword", "철 검", 19, Currency.COIN, 20, () -> new ItemStack(Items.IRON_SWORD)),
			new Entry("iron_axe", "철 도끼", 20, Currency.COIN, 20, () -> new ItemStack(Items.IRON_AXE)),
			new Entry("bow", "활", 21, Currency.COIN, 20, () -> new ItemStack(Items.BOW)),
			new Entry("arrow", "화살 16개", 22, Currency.COIN, 8, () -> new ItemStack(Items.ARROW, 16)),
			new Entry("iron_pickaxe", "철 곡괭이", 23, Currency.COIN, 10, () -> new ItemStack(Items.IRON_PICKAXE)),
			new Entry("golden_apple", "황금 사과", 24, Currency.COIN, 30, () -> new ItemStack(Items.GOLDEN_APPLE)),
			new Entry("cooked_beef", "스테이크 8개", 25, Currency.COIN, 5, () -> new ItemStack(Items.COOKED_BEEF, 8)),
			// 물약 (에메랄드)
			new Entry("potion_healing", "치유 물약 II (투척)", 28, Currency.EMERALD, 2,
					() -> PotionContentsComponent.createStack(Items.SPLASH_POTION, Potions.STRONG_HEALING)),
			new Entry("potion_regen", "재생 물약", 29, Currency.EMERALD, 2,
					() -> PotionContentsComponent.createStack(Items.POTION, Potions.REGENERATION)),
			new Entry("potion_swiftness", "신속 물약", 30, Currency.EMERALD, 1,
					() -> PotionContentsComponent.createStack(Items.POTION, Potions.SWIFTNESS)),
			new Entry("potion_strength", "힘 물약", 31, Currency.EMERALD, 3,
					() -> PotionContentsComponent.createStack(Items.POTION, Potions.STRENGTH)),
			new Entry("potion_fire_res", "화염 저항 물약", 32, Currency.EMERALD, 1,
					() -> PotionContentsComponent.createStack(Items.POTION, Potions.FIRE_RESISTANCE)),
			new Entry("potion_poison", "독 물약 (투척)", 33, Currency.EMERALD, 2,
					() -> PotionContentsComponent.createStack(Items.SPLASH_POTION, Potions.POISON)),
			new Entry("potion_slowness", "구속 물약 (투척)", 34, Currency.EMERALD, 2,
					() -> PotionContentsComponent.createStack(Items.SPLASH_POTION, Potions.SLOWNESS)),
			// 에메랄드 교환
			new Entry("emerald", "에메랄드 1개", 38, Currency.COIN, 20, () -> new ItemStack(Items.EMERALD)),
			new Entry("cobble_to_diamond", "조약돌 → 다이아몬드 1개", 40, Currency.COBBLESTONE, 32, () -> new ItemStack(Items.DIAMOND)),
			new Entry("cobble_to_emerald", "조약돌 → 에메랄드 1개", 41, Currency.COBBLESTONE, 32, () -> new ItemStack(Items.EMERALD))
	);
}
