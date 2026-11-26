package com.castlewar.shop;

import com.castlewar.game.CastleData;
import com.castlewar.game.CwTeam;
import com.castlewar.game.GameManager;
import com.castlewar.game.GameState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SimpleInventory;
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

/** 포탑 상점 UI: 탑 4개에 스켈레톤 설치/업그레이드 (다이아몬드 사용). */
public class TurretShopScreenHandler extends GenericContainerScreenHandler {
	private static final int[] TOWER_SLOTS = {10, 12, 14, 16};
	private static final int INFO = 22;

	private final ServerPlayerEntity player;
	private final SimpleInventory inv;

	public static void open(ServerPlayerEntity player) {
		player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
				(syncId, pinv, p) -> new TurretShopScreenHandler(syncId, pinv, new SimpleInventory(27), player),
				Text.literal("🏹 포탑 상점")));
	}

	private TurretShopScreenHandler(int syncId, PlayerInventory pinv, SimpleInventory inv, ServerPlayerEntity player) {
		super(ScreenHandlerType.GENERIC_9X3, syncId, pinv, inv, 3);
		this.player = player;
		this.inv = inv;
		refresh();
	}

	private void refresh() {
		for (int i = 0; i < 27; i++) inv.setStack(i, GuiItems.filler());
		GameState gs = GameState.get(player.getServer());
		CwTeam team = gs.teamOf(player.getUuid());
		CastleData castle = team != null ? gs.castle(team) : null;
		int diamonds = player.getInventory().count(Items.DIAMOND);
		inv.setStack(INFO, GuiItems.named(Items.DIAMOND,
				Text.literal("보유 다이아몬드: " + diamonds).formatted(Formatting.AQUA, Formatting.BOLD),
				"설치 1개 → 2렙 2개 → 3렙 4개 → 4렙 8개 → 5렙 16개",
				"공격력 = 레벨"));
		if (team == null || castle == null) {
			inv.setStack(13, GuiItems.named(Items.BARRIER, Text.literal("팀 또는 성이 없어요").formatted(Formatting.RED)));
			return;
		}
		int[] lv = gs.turretLevel.get(team);
		for (int i = 0; i < 4; i++) {
			int level = lv[i];
			String name = (i + 1) + "번 " + castle.towerName(i);
			ItemStack icon;
			if (level >= 5) {
				icon = GuiItems.named(Items.WITHER_SKELETON_SKULL, Text.literal(name + " - Lv.5 (MAX)").formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD),
						"공격력 5", "최대 레벨이에요!");
			} else if (level == 0) {
				icon = GuiItems.named(Items.BONE, Text.literal(name + " - 비어있음").formatted(Formatting.WHITE, Formatting.BOLD),
						"클릭해서 스켈레톤 설치", "비용: 다이아몬드 " + GameManager.turretCost(1) + "개");
			} else {
				icon = GuiItems.named(Items.SKELETON_SKULL, Text.literal(name + " - Lv." + level).formatted(Formatting.GREEN, Formatting.BOLD),
						"공격력 " + level,
						"클릭해서 Lv." + (level + 1) + " 업그레이드",
						"비용: 다이아몬드 " + GameManager.turretCost(level + 1) + "개");
			}
			icon.setCount(Math.max(1, level));
			inv.setStack(TOWER_SLOTS[i], icon);
		}
	}

	@Override
	public void onSlotClick(int slot, int button, SlotActionType action, PlayerEntity p) {
		if (slot < 0 || slot >= 27) return;
		if (action != SlotActionType.PICKUP && action != SlotActionType.QUICK_MOVE) return;
		for (int i = 0; i < 4; i++) {
			if (TOWER_SLOTS[i] != slot) continue;
			String err = GameManager.buyTurret(player, i);
			if (err != null) {
				player.playSoundToPlayer(SoundEvents.ENTITY_VILLAGER_NO, SoundCategory.MASTER, 0.7f, 1.0f);
				player.sendMessage(Text.literal(err).formatted(Formatting.RED), true);
			} else {
				player.sendMessage(Text.literal("포탑 설치/업그레이드 완료!").formatted(Formatting.GREEN), true);
			}
		}
		refresh();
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
