package com.castlewar.shop;

import com.castlewar.game.Coins;
import com.castlewar.game.CwConfig;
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

/** 구매/판매 상점 UI (6줄 상자 화면). */
public class ShopScreenHandler extends GenericContainerScreenHandler {
	private static final int TAB_BUY = 2, TAB_SELL = 6, COIN = 4, SELL_ALL = 40;
	private static final int[] EGG_SLOTS = {19, 20, 21, 23, 24, 25};
	private static final int[] ORE_SLOTS = {20, 21, 23, 24};
	private static final Item[] ORES = {Items.COBBLESTONE, Items.IRON_INGOT, Items.GOLD_INGOT, Items.DIAMOND};
	private static final String[] ORE_NAMES = {"조약돌", "철", "금", "다이아몬드"};

	private final ServerPlayerEntity player;
	private final SimpleInventory inv;
	private boolean sellTab = false;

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

	private static int sellPrice(int i) {
		CwConfig c = CwConfig.get();
		return switch (i) {
			case 0 -> c.sellCobblestone;
			case 1 -> c.sellIron;
			case 2 -> c.sellGold;
			default -> c.sellDiamond;
		};
	}

	private void refresh() {
		for (int i = 0; i < 54; i++) inv.setStack(i, GuiItems.filler());
		for (int i = 9; i < 54; i++) inv.setStack(i, ItemStack.EMPTY);
		inv.setStack(TAB_BUY, GuiItems.named(sellTab ? Items.EMERALD : Items.EMERALD_BLOCK,
				Text.literal("🛒 구매").formatted(Formatting.GREEN, Formatting.BOLD), sellTab ? "클릭해서 구매 탭 열기" : "▶ 현재 탭"));
		inv.setStack(TAB_SELL, GuiItems.named(sellTab ? Items.GOLD_BLOCK : Items.GOLD_INGOT,
				Text.literal("💰 판매").formatted(Formatting.GOLD, Formatting.BOLD), sellTab ? "▶ 현재 탭" : "클릭해서 판매 탭 열기"));
		inv.setStack(COIN, GuiItems.named(Items.SUNFLOWER,
				Text.literal("보유 코인: " + Coins.get(player)).formatted(Formatting.YELLOW, Formatting.BOLD)));

		if (!sellTab) {
			MobKind[] kinds = MobKind.values();
			for (int i = 0; i < kinds.length && i < EGG_SLOTS.length; i++) {
				MobKind k = kinds[i];
				CwConfig.MobStats s = CwConfig.get().stats(k);
				inv.setStack(EGG_SLOTS[i], GuiItems.named(new ItemStack(CwItems.egg(k)),
						Text.literal(k.korean + " 스폰알").formatted(Formatting.AQUA, Formatting.BOLD),
						k.description(),
						"체력 " + s.hp + " / 공격력 " + s.atk,
						"",
						"가격: " + s.price + " 코인",
						"좌클릭: 1개 구매 / 쉬프트+클릭: 5개 구매"));
			}
		} else {
			for (int i = 0; i < ORES.length; i++) {
				int have = player.getInventory().count(ORES[i]);
				inv.setStack(ORE_SLOTS[i], GuiItems.named(ORES[i],
						Text.literal(ORE_NAMES[i] + " 판매").formatted(Formatting.WHITE, Formatting.BOLD),
						"개당 " + sellPrice(i) + " 코인",
						"보유: " + have + "개",
						"",
						"좌클릭: 1개 판매 / 쉬프트+클릭: 전부 판매"));
			}
			int total = 0;
			for (int i = 0; i < ORES.length; i++) total += player.getInventory().count(ORES[i]) * sellPrice(i);
			inv.setStack(SELL_ALL, GuiItems.named(Items.HOPPER,
					Text.literal("📦 인벤토리 광물 전부 팔기").formatted(Formatting.GOLD, Formatting.BOLD),
					"조약돌, 철, 금, 다이아몬드를 전부 팝니다",
					"받는 코인: " + total));
		}
	}

	@Override
	public void onSlotClick(int slot, int button, SlotActionType action, PlayerEntity p) {
		if (slot < 0 || slot >= 54) return; // 플레이어 인벤토리 조작 막기
		boolean shift = action == SlotActionType.QUICK_MOVE;
		if (action != SlotActionType.PICKUP && !shift) return;
		if (slot == TAB_BUY) {
			sellTab = false;
			click();
		} else if (slot == TAB_SELL) {
			sellTab = true;
			click();
		} else if (!sellTab) {
			for (int i = 0; i < EGG_SLOTS.length; i++) if (EGG_SLOTS[i] == slot) buy(MobKind.values()[i], shift ? 5 : 1);
		} else {
			for (int i = 0; i < ORE_SLOTS.length; i++) if (ORE_SLOTS[i] == slot) sell(i, shift ? Integer.MAX_VALUE : 1);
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

	private void buy(MobKind kind, int count) {
		int price = CwConfig.get().stats(kind).price;
		int bought = 0;
		for (int i = 0; i < count; i++) {
			if (!Coins.spend(player, price)) break;
			ItemStack egg = new ItemStack(CwItems.egg(kind));
			if (!player.getInventory().insertStack(egg)) player.dropItem(egg, false);
			bought++;
		}
		if (bought > 0) {
			player.playSoundToPlayer(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.MASTER, 0.7f, 1.2f);
			player.sendMessage(Text.literal(kind.korean + " 스폰알 " + bought + "개 구매!").formatted(Formatting.GREEN), true);
		} else {
			player.playSoundToPlayer(SoundEvents.ENTITY_VILLAGER_NO, SoundCategory.MASTER, 0.7f, 1.0f);
			player.sendMessage(Text.literal("코인이 부족해요! (필요: " + price + ")").formatted(Formatting.RED), true);
		}
	}

	private int sellSilently(int oreIndex, int max) {
		int have = player.getInventory().count(ORES[oreIndex]);
		int n = Math.min(have, max);
		if (n <= 0) return 0;
		com.castlewar.game.GameManager.removeItems(player, ORES[oreIndex], n);
		int coins = n * sellPrice(oreIndex);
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
