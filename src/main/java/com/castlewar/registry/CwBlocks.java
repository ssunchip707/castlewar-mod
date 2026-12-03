package com.castlewar.registry;

import com.castlewar.CastleWar;
import com.castlewar.block.CastleGateBlock;
import com.castlewar.block.DepletedOreBlock;
import com.castlewar.block.OreStoneBlock;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.MapColor;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;

public class CwBlocks {
	public static final Block ORE_STONE = register("ore_stone", new OreStoneBlock(AbstractBlock.Settings.create()
			.mapColor(MapColor.DEEPSLATE_GRAY).strength(1.2f, 6.0f).sounds(BlockSoundGroup.DEEPSLATE)));

	public static final Block DEPLETED_ORE = register("depleted_ore", new DepletedOreBlock(AbstractBlock.Settings.create()
			.mapColor(MapColor.BLACK).strength(-1.0f, 3600000.0f).dropsNothing().sounds(BlockSoundGroup.STONE)));

	public static final Block CASTLE_GATE = register("castle_gate", new CastleGateBlock(AbstractBlock.Settings.create()
			.mapColor(MapColor.LIGHT_BLUE).strength(-1.0f, 3600000.0f).dropsNothing().sounds(BlockSoundGroup.GLASS)
			.nonOpaque().dynamicBounds().luminance(s -> 6)
			.allowsSpawning((s, w, p, t) -> false).solidBlock((s, w, p) -> false)
			.suffocates((s, w, p) -> false).blockVision((s, w, p) -> false)));

	public static final Block CASTLE_CORE = register("castle_core", new Block(AbstractBlock.Settings.create()
			.mapColor(MapColor.PURPLE).strength(-1.0f, 3600000.0f).dropsNothing().luminance(s -> 10).sounds(BlockSoundGroup.AMETHYST_BLOCK)));

	private static Block register(String name, Block block) {
		return Registry.register(Registries.BLOCK, CastleWar.id(name), block);
	}

	public static void init() {}
}
