package com.aot.client;

import com.aot.entity.TitanKind;
import com.aot.registry.AotEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class AotClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		for (TitanKind k : TitanKind.values()) {
			if (k.hasModel()) EntityRendererRegistry.register(AotEntities.type(k), ctx -> new TitanGeoRenderer(ctx, k));
			else EntityRendererRegistry.register(AotEntities.type(k), ctx -> new TitanRenderer(ctx, k));
		}
	}
}
