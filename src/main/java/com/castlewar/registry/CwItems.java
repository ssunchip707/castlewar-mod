package com.castlewar.registry;

import com.castlewar.CastleWar;
import com.castlewar.game.MobKind;
import com.castlewar.item.MonsterEggItem;
import com.castlewar.item.ShopEggItem;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;

import java.util.EnumMap;
import java.util.Map;

public class CwItems {
	public static final Item ORE_STONE = block(CwBlocks.ORE_STONE);
	public static final Item CASTLE_GATE = block(CwBlocks.CASTLE_GATE);
	public static final Item CASTLE_CORE = block(CwBlocks.CASTLE_CORE);

	public static final Item SHOP_EGG = register("shop_egg", new ShopEggItem(false, new Item.Settings()));
	public static final Item TURRET_SHOP_EGG = register("turret_shop_egg", new ShopEggItem(true, new Item.Settings()));

	public static final Map<MobKind, MonsterEggItem> EGGS = new EnumMap<>(MobKind.class);

	static {
		for (MobKind k : MobKind.values()) {
			EGGS.put(k, (MonsterEggItem) register(k.id + "_egg", new MonsterEggItem(k, new Item.Settings())));
		}
	}

	public static final ItemGroup GROUP = Registry.register(Registries.ITEM_GROUP, CastleWar.id("main"), FabricItemGroup.builder()
			.icon(() -> new ItemStack(CASTLE_CORE))
			.displayName(Text.literal("성 전쟁"))
			.entries((ctx, entries) -> {
				entries.add(ORE_STONE);
				entries.add(SHOP_EGG);
				entries.add(TURRET_SHOP_EGG);
				for (MobKind k : MobKind.values()) entries.add(EGGS.get(k));
				entries.add(CASTLE_GATE);
				entries.add(CASTLE_CORE);
			})
			.build());

	public static MonsterEggItem egg(MobKind kind) {
		return EGGS.get(kind);
	}

	private static Item block(Block b) {
		return Registry.register(Registries.ITEM, Registries.BLOCK.getId(b), new BlockItem(b, new Item.Settings()));
	}

	private static Item register(String name, Item item) {
		return Registry.register(Registries.ITEM, CastleWar.id(name), item);
	}

	public static void init() {}
}
