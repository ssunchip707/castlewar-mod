package com.castlewar.client;

import com.castlewar.game.MobKind;
import com.castlewar.net.OpenSummonPayload;
import com.castlewar.registry.CwItems;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import com.castlewar.registry.CwBlocks;
import com.castlewar.registry.CwEntities;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.entity.FlyingItemEntityRenderer;

public class CastleWarClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(OpenSummonPayload.ID, (payload, context) -> {
			MinecraftClient client = context.client();
			client.execute(() -> client.setScreen(new SummonScreen(payload)));
		});

		for (MobKind k : MobKind.values()) {
			ColorProviderRegistry.ITEM.register((stack, tintIndex) -> 0xFF000000 | (tintIndex == 0 ? k.eggPrimary : k.eggSecondary), CwItems.egg(k));
		}
		ColorProviderRegistry.ITEM.register((stack, tintIndex) -> 0xFF000000 | (tintIndex == 0 ? 0x563C33 : 0x22BB22), CwItems.SHOP_EGG);
		ColorProviderRegistry.ITEM.register((stack, tintIndex) -> 0xFF000000 | (tintIndex == 0 ? 0x563C33 : 0x33CCFF), CwItems.TURRET_SHOP_EGG);

		WorldRenderEvents.BEFORE_DEBUG_RENDER.register(SummonScreen::renderPreview);

		EntityRendererRegistry.register(CwEntities.FIREBALL, ctx -> new FlyingItemEntityRenderer<>(ctx, 3.0f, true));
		BlockRenderLayerMap.INSTANCE.putBlock(CwBlocks.CASTLE_GATE, RenderLayer.getTranslucent());
	}
}
