package com.castlewar.shop;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.List;

public class GuiItems {
	public static ItemStack named(Item item, Text name, String... lore) {
		return named(new ItemStack(item), name, lore);
	}

	public static ItemStack named(ItemStack stack, Text name, String... lore) {
		stack.set(DataComponentTypes.CUSTOM_NAME, name.copy().styled(s -> s.withItalic(false)));
		List<Text> lines = new ArrayList<>();
		for (String l : lore) lines.add(Text.literal(l).styled(s -> s.withItalic(false).withColor(Formatting.GRAY)));
		stack.set(DataComponentTypes.LORE, new LoreComponent(lines));
		return stack;
	}

	public static ItemStack filler() {
		return named(Items.GRAY_STAINED_GLASS_PANE, Text.literal(" "));
	}
}
