package com.castlewar.shop;

import com.castlewar.game.Coins;
import com.castlewar.game.CwConfig;
import com.castlewar.game.GameManager;
import com.castlewar.game.MobKind;
import com.castlewar.registry.CwItems;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.List;

/** 상점 UI (6줄 상자 화면): 몬스터 / 플레이어 / 강화 / 판매 탭. */
public class ShopScreenHandler extends GenericContainerScreenHandler {
	private enum Tab { MOBS, PLAYER, UPGRADE, SELL }

	private static final int TAB_MOBS = 1, TAB_PLAYER = 3, TAB_UPGRADE = 5, TAB_SELL = 7, COIN = 8, SELL_ALL = 40;
	/** MobKind 순서대로: 공격 몬스터 9종 + 수비 철골렘 */
	private static final int[] EGG_SLOTS = {19, 20, 21, 22, 23, 24, 25, 29, 30, 33};
	private static final int HELD = 13;
	private static final int[] UPGRADE_SLOTS = {28, 30, 32, 34};
	private static final int[] ORE_SLOTS = {20, 21, 23, 24};
	private static final Item[] ORES = {Items.COBBLESTONE, Items.IRON_INGOT, Items.GOLD_INGOT, Items.DIAMOND};
	private static final String[] ORE_NAMES = {"조약돌", "철", "금", "다이아몬드"};

	private final ServerPlayerEntity player;
	private final SimpleInventory inv;
	private Tab tab = Tab.MOBS;

	public static void open(ServerPlayerEntity player) {
		player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
				(syncId, pinv, p) -> new ShopScreenHandler(syncId, pinv, new SimpleInventory(54), player),
				Text.literal("💰 상점")));
	}

	private ShopScreenHandler(int syncId, PlayerInventory pinv, SimpleInventory inv, ServerPlayerEntity player) {
		super(ScreenHandlerType.GENERIC_9X6, syncId, pinv, inv, 6);
		this.player = player;
		this.inv = inv;
		refresh();
	}

	/** 한 번에 파는 묶음 크기 (조약돌은 반 세트 32개) */
	private static int unit(int i) {
		return i == 0 ? 32 : 1;
	}

	private static int sellPrice(int i) {
		CwConfig c = CwConfig.get();
		return switch (i) {
			case 0 -> c.sellCobblestone;
			case 1 -> c.sellIron;
			case 2 -> c.sellGold;
			default -> c.sellDiamond;
		};
	}

	private ItemStack tabIcon(Tab t, Item on, Item off, Text name) {
		return GuiItems.named(tab == t ? on : off, name, tab == t ? "▶ 현재 탭" : "클릭해서 열기");
	}

	private void refresh() {
		for (int i = 0; i < 9; i++) inv.setStack(i, GuiItems.filler());
		for (int i = 9; i < 54; i++) inv.setStack(i, ItemStack.EMPTY);
		inv.setStack(TAB_MOBS, tabIcon(Tab.MOBS, Items.ZOMBIE_HEAD, Items.ZOMBIE_HEAD,
				Text.literal("👾 몬스터").formatted(Formatting.GREEN, Formatting.BOLD)));
		inv.setStack(TAB_PLAYER, tabIcon(Tab.PLAYER, Items.IRON_CHESTPLATE, Items.IRON_CHESTPLATE,
				Text.literal("🛡 플레이어").formatted(Formatting.AQUA, Formatting.BOLD)));
		inv.setStack(TAB_UPGRADE, tabIcon(Tab.UPGRADE, Items.ENCHANTING_TABLE, Items.ENCHANTED_BOOK,
				Text.literal("✨ 강화").formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD)));
		inv.setStack(TAB_SELL, tabIcon(Tab.SELL, Items.GOLD_BLOCK, Items.GOLD_INGOT,
				Text.literal("💰 판매").formatted(Formatting.GOLD, Formatting.BOLD)));
		int emeralds = player.getInventory().count(Items.EMERALD);
		inv.setStack(COIN, GuiItems.named(Items.SUNFLOWER,
				Text.literal("보유 코인: " + Coins.get(player)).formatted(Formatting.YELLOW, Formatting.BOLD),
				"보유 에메랄드: " + emeralds + "개",
				"보유 철: " + player.getInventory().count(Items.IRON_INGOT) + "개"));

		switch (tab) {
			case MOBS -> {
				MobKind[] kinds = MobKind.values();
				for (int i = 0; i < kinds.length && i < EGG_SLOTS.length; i++) {
					MobKind k = kinds[i];
					CwConfig.MobStats s = CwConfig.get().stats(k);
					inv.setStack(EGG_SLOTS[i], GuiItems.named(new ItemStack(CwItems.egg(k)),
							Text.literal(k.korean + " 스폰알").formatted(k.defender() ? Formatting.GOLD : Formatting.AQUA, Formatting.BOLD),
							k.description(),
							"체력 " + s.hp + " / 공격력 " + CwConfig.num(s.atk),
							"",
							"가격: " + s.priceText(),
							"좌클릭: 1개 구매 / 쉬프트+클릭: 5개 구매"));
				}
			}
			case PLAYER -> {
				inv.setStack(9, GuiItems.named(Items.IRON_CHESTPLATE, Text.literal("방어구").formatted(Formatting.GRAY)));
				inv.setStack(18, GuiItems.named(Items.IRON_SWORD, Text.literal("무기 / 도구 / 음식").formatted(Formatting.GRAY)));
				inv.setStack(27, GuiItems.named(Items.BREWING_STAND, Text.literal("물약 (에메랄드)").formatted(Formatting.LIGHT_PURPLE)));
				inv.setStack(36, GuiItems.named(Items.EMERALD, Text.literal("교환").formatted(Formatting.GREEN),
						"코인 → 에메랄드"));
				for (PlayerShop.Entry e : PlayerShop.ENTRIES) {
					ItemStack icon = e.item().get();
					inv.setStack(e.slot(), GuiItems.named(icon,
							Text.literal(e.korean()).formatted(e.currency() == PlayerShop.Currency.EMERALD ? Formatting.LIGHT_PURPLE : e.currency() == PlayerShop.Currency.COBBLESTONE ? Formatting.GREEN : Formatting.WHITE, Formatting.BOLD),
							"가격: " + e.priceText(),
							"좌클릭: 1개 구매 / 쉬프트+클릭: 5개 구매"));
				}
			}
			case UPGRADE -> {
				ItemStack held = player.getMainHandStack();
				if (held.isEmpty()) {
					inv.setStack(HELD, GuiItems.named(Items.BARRIER, Text.literal("손에 든 아이템이 없어요").formatted(Formatting.RED, Formatting.BOLD),
							"강화할 아이템을 손에 들고 상점을 열어주세요"));
				} else {
					ItemStack show = held.copy();
					show.setCount(1);
					inv.setStack(HELD, GuiItems.named(show, Text.literal("강화할 아이템: ").formatted(Formatting.YELLOW, Formatting.BOLD).append(held.getName()),
							"손에 든 아이템을 강화해요"));
				}
				Upgrades.Kind[] kinds = Upgrades.Kind.values();
				for (int i = 0; i < kinds.length; i++) {
					Upgrades.Kind k = kinds[i];
					List<String> lore = new ArrayList<>();
					lore.add("대상: " + k.target);
					int cur = k.accepts(held) ? Upgrades.level(player, k, held) : 0;
					String title;
					if (!k.accepts(held)) {
						title = k.korean + " 강화";
						lore.add("§c손에 든 아이템에는 쓸 수 없어요");
						lore.add("");
						for (int lv = 1; lv <= Upgrades.MAX; lv++) {
							lore.add("§7" + lv + "단계: " + k.chance(lv) + "% / " + k.price(lv) + "코인" + (k.breaksOnFail(lv) ? " (실패 시 파괴)" : ""));
						}
					} else if (cur >= Upgrades.MAX) {
						title = k.korean + " " + cur + "단계 (MAX)";
						lore.add("§a최대 단계예요!");
					} else {
						int next = cur + 1;
						title = k.korean + " " + cur + " → " + next + "단계";
						lore.add("");
						lore.add("성공 확률: §a" + k.chance(next) + "%");
						lore.add("실패하면: " + (k.breaksOnFail(next) ? "§c아이템 파괴!" : "§e변화 없음"));
						lore.add("가격: §e" + k.price(next) + " 코인");
						lore.add("");
						lore.add("클릭해서 강화");
					}
					inv.setStack(UPGRADE_SLOTS[i], GuiItems.named(k.icon,
							Text.literal(title).formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD), lore.toArray(new String[0])));
				}
				inv.setStack(49, GuiItems.named(Items.BOOK, Text.literal("강화 방법").formatted(Formatting.WHITE, Formatting.BOLD),
						"1. 강화할 아이템을 손에 든다",
						"2. 상점을 열고 강화 탭에서 클릭",
						"효율/행운: 곡괭이, 보호: 갑옷, 날카: 검/도끼",
						"§c실패하면 아이템이 부서질 수 있어요!"));
			}
			case SELL -> {
				for (int i = 0; i < ORES.length; i++) {
					int have = player.getInventory().count(ORES[i]);
					inv.setStack(ORE_SLOTS[i], GuiItems.named(ORES[i],
							Text.literal(ORE_NAMES[i] + " 판매").formatted(Formatting.WHITE, Formatting.BOLD),
							(unit(i) > 1 ? unit(i) + "개(반 세트)당 " : "개당 ") + sellPrice(i) + " 코인",
							"보유: " + have + "개",
							"",
							unit(i) > 1 ? "좌클릭: " + unit(i) + "개 판매 / 쉬프트+클릭: 전부 판매" : "좌클릭: 1개 판매 / 쉬프트+클릭: 전부 판매"));
				}
				int total = 0;
				for (int i = 0; i < ORES.length; i++) total += player.getInventory().count(ORES[i]) / unit(i) * sellPrice(i);
				inv.setStack(SELL_ALL, GuiItems.named(Items.HOPPER,
						Text.literal("📦 인벤토리 광물 전부 팔기").formatted(Formatting.GOLD, Formatting.BOLD),
						"조약돌(32개 단위), 철, 금, 다이아몬드를 전부 팝니다",
						"받는 코인: " + total));
			}
		}
	}

	@Override
	public void onSlotClick(int slot, int button, SlotActionType action, PlayerEntity p) {
		if (slot < 0 || slot >= 54) return; // 플레이어 인벤토리 조작 막기
		boolean shift = action == SlotActionType.QUICK_MOVE;
		if (action != SlotActionType.PICKUP && !shift) return;
		if (slot == TAB_MOBS) {
			tab = Tab.MOBS;
			click();
		} else if (slot == TAB_PLAYER) {
			tab = Tab.PLAYER;
			click();
		} else if (slot == TAB_UPGRADE) {
			tab = Tab.UPGRADE;
			click();
		} else if (slot == TAB_SELL) {
			tab = Tab.SELL;
			click();
		} else if (tab == Tab.UPGRADE) {
			for (int i = 0; i < UPGRADE_SLOTS.length; i++) if (UPGRADE_SLOTS[i] == slot) Upgrades.tryUpgrade(player, Upgrades.Kind.values()[i]);
		} else if (tab == Tab.MOBS) {
			for (int i = 0; i < EGG_SLOTS.length; i++) if (EGG_SLOTS[i] == slot) buyMob(MobKind.values()[i], shift ? 5 : 1);
		} else if (tab == Tab.PLAYER) {
			for (PlayerShop.Entry e : PlayerShop.ENTRIES) if (e.slot() == slot) buyItem(e, shift ? 5 : 1);
		} else {
			for (int i = 0; i < ORE_SLOTS.length; i++) if (ORE_SLOTS[i] == slot) sell(i, shift ? Integer.MAX_VALUE : unit(i));
			if (slot == SELL_ALL) {
				int got = 0;
				for (int i = 0; i < ORES.length; i++) got += sellSilently(i, Integer.MAX_VALUE);
				feedbackSell(got);
			}
		}
		refresh();
	}

	private void click() {
		player.playSoundToPlayer(SoundEvents.UI_BUTTON_CLICK.value(), SoundCategory.MASTER, 0.5f, 1.0f);
	}

	private void give(ItemStack stack) {
		if (!player.getInventory().insertStack(stack)) player.dropItem(stack, false);
	}

	private void buyMob(MobKind kind, int count) {
		CwConfig.MobStats s = CwConfig.get().stats(kind);
		int bought = 0;
		String why = null;
		for (int i = 0; i < count; i++) {
			if (Coins.get(player) < s.price) { why = "코인이 부족해요! (필요: " + s.price + ")"; break; }
			if (s.emeralds > 0 && player.getInventory().count(Items.EMERALD) < s.emeralds) {
				why = "에메랄드가 부족해요! (필요: " + s.emeralds + "개)";
				break;
			}
			if (s.iron > 0 && player.getInventory().count(Items.IRON_INGOT) < s.iron) {
				why = "철이 부족해요! (필요: " + s.iron + "개)";
				break;
			}
			if (s.price > 0) Coins.spend(player, s.price);
			if (s.emeralds > 0) GameManager.removeItems(player, Items.EMERALD, s.emeralds);
			if (s.iron > 0) GameManager.removeItems(player, Items.IRON_INGOT, s.iron);
			give(new ItemStack(CwItems.egg(kind)));
			bought++;
		}
		feedbackBuy(kind.korean + " 스폰알", bought, why);
	}

	private void buyItem(PlayerShop.Entry e, int count) {
		int price = e.price();
		int bought = 0;
		String why = null;
		for (int i = 0; i < count; i++) {
			if (e.currency() == PlayerShop.Currency.COIN) {
				if (!Coins.spend(player, price)) { why = "코인이 부족해요! (필요: " + price + ")"; break; }
			} else {
				Item pay = e.currency() == PlayerShop.Currency.EMERALD ? Items.EMERALD : Items.COBBLESTONE;
				if (player.getInventory().count(pay) < price) {
					why = (pay == Items.EMERALD ? "에메랄드가" : "조약돌이") + " 부족해요! (필요: " + price + "개)";
					break;
				}
				GameManager.removeItems(player, pay, price);
			}
			give(e.item().get());
			bought++;
		}
		feedbackBuy(e.korean(), bought, why);
	}

	private void feedbackBuy(String name, int bought, String why) {
		if (bought > 0) {
			player.playSoundToPlayer(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.MASTER, 0.7f, 1.2f);
			player.sendMessage(Text.literal(name + " " + bought + "개 구매!").formatted(Formatting.GREEN), true);
		} else {
			player.playSoundToPlayer(SoundEvents.ENTITY_VILLAGER_NO, SoundCategory.MASTER, 0.7f, 1.0f);
			player.sendMessage(Text.literal(why != null ? why : "구매할 수 없어요!").formatted(Formatting.RED), true);
		}
	}

	private int sellSilently(int oreIndex, int max) {
		int have = player.getInventory().count(ORES[oreIndex]);
		int u = unit(oreIndex);
		int bundles = Math.min(have, max) / u;
		if (bundles <= 0) return 0;
		GameManager.removeItems(player, ORES[oreIndex], bundles * u);
		int coins = bundles * sellPrice(oreIndex);
		Coins.add(player, coins);
		return coins;
	}

	private void sell(int oreIndex, int max) {
		feedbackSell(sellSilently(oreIndex, max));
	}

	private void feedbackSell(int got) {
		if (got > 0) {
			player.playSoundToPlayer(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.MASTER, 0.7f, 1.0f);
			player.sendMessage(Text.literal("+" + got + " 코인").formatted(Formatting.GOLD), true);
		} else {
			player.playSoundToPlayer(SoundEvents.ENTITY_VILLAGER_NO, SoundCategory.MASTER, 0.7f, 1.0f);
			player.sendMessage(Text.literal("팔 광물이 없어요!").formatted(Formatting.RED), true);
		}
	}

	@Override
	public ItemStack quickMove(PlayerEntity p, int slot) {
		return ItemStack.EMPTY;
	}

	@Override
	public boolean canUse(PlayerEntity p) {
		return true;
	}
}
