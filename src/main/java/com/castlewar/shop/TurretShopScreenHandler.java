package com.castlewar.shop;

import com.castlewar.game.CastleData;
import com.castlewar.game.Coins;
import com.castlewar.game.CwConfig;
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

/** 포탑 상점 UI: 탑 4개의 스켈레톤 수를 코인으로 늘린다. */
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
		CwConfig cfg = CwConfig.get();
		inv.setStack(INFO, GuiItems.named(Items.SUNFLOWER,
				Text.literal("보유 코인: " + Coins.get(player)).formatted(Formatting.YELLOW, Formatting.BOLD),
				"탑마다 1단계 스켈레톤 1마리가 기본으로 있어요",
				"2단계 " + cfg.turretPrice(2) + "코인 → 2마리",
				"3단계 " + cfg.turretPrice(3) + "코인 → 3마리",
				"4단계 " + cfg.turretPrice(4) + "코인 → 4마리",
				"한 마리 공격력 " + cfg.turretAtk));
		if (team == null || castle == null) {
			inv.setStack(13, GuiItems.named(Items.BARRIER, Text.literal("팀 또는 성이 없어요").formatted(Formatting.RED)));
			return;
		}
		int[] lv = gs.turretLevel.get(team);
		for (int i = 0; i < 4; i++) {
			int level = Math.max(1, lv[i]);
			String name = (i + 1) + "번 " + castle.towerName(i);
			ItemStack icon;
			if (level >= GameManager.TURRET_MAX) {
				icon = GuiItems.named(Items.WITHER_SKELETON_SKULL, Text.literal(name + " - " + level + "단계 (MAX)").formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD),
						"스켈레톤 " + level + "마리", "최대 단계예요!");
			} else {
				icon = GuiItems.named(Items.SKELETON_SKULL, Text.literal(name + " - " + level + "단계").formatted(Formatting.GREEN, Formatting.BOLD),
						"스켈레톤 " + level + "마리 (한 마리 공격력 " + cfg.turretAtk + ")",
						"클릭해서 " + (level + 1) + "단계로 업그레이드",
						"→ 스켈레톤 " + (level + 1) + "마리",
						"비용: " + GameManager.turretCost(level + 1) + " 코인");
			}
			icon.setCount(level);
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
				player.sendMessage(Text.literal("포탑 업그레이드 완료!").formatted(Formatting.GREEN), true);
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
