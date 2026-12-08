package com.aot;

import com.aot.build.MapBuilder;
import com.aot.command.AotCommands;
import com.aot.game.AotSettings;
import com.aot.game.WaveManager;
import com.aot.registry.AotEntities;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AotMod implements ModInitializer {
	public static final String MOD_ID = "aot";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.of(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		AotSettings.load();
		AotEntities.init();

		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> AotCommands.register(dispatcher));
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			MapBuilder.tick(server);
			WaveManager.tick(server);
		});
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			MapBuilder.onJoin(handler.player);
			WaveManager.onJoin(handler.player);
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			MapBuilder.cancel();
			WaveManager.stop(server, false);
		});
	}
}
