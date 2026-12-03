package com.castlewar;

import com.castlewar.command.CwCommands;
import com.castlewar.game.CwConfig;
import com.castlewar.game.GameManager;
import com.castlewar.mob.MobSetup;
import com.castlewar.net.OpenSummonPayload;
import com.castlewar.net.SummonRequestPayload;
import com.castlewar.registry.CwBlocks;
import com.castlewar.registry.CwItems;
import com.castlewar.shop.ShopScreenHandler;
import com.castlewar.shop.TurretShopScreenHandler;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CastleWar implements ModInitializer {
	public static final String MOD_ID = "castlewar";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.of(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		CwConfig.load();
		CwBlocks.init();
		CwItems.init();
		com.castlewar.registry.CwEntities.init();

		PayloadTypeRegistry.playS2C().register(OpenSummonPayload.ID, OpenSummonPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(SummonRequestPayload.ID, SummonRequestPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(SummonRequestPayload.ID, (payload, context) -> {
			ServerPlayerEntity player = context.player();
			context.server().execute(() -> GameManager.handleSummon(player, payload.kind(), payload.ground()));
		});

		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> CwCommands.register(dispatcher));

		ServerLifecycleEvents.SERVER_STARTED.register(GameManager::onServerStarted);
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> GameManager.onServerStopped());
		ServerTickEvents.END_SERVER_TICK.register(GameManager::tick);
		ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> MobSetup.onLoad(entity));

		// 상점 NPC 우클릭
		UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
			if (world.isClient() || hand != Hand.MAIN_HAND) return ActionResult.PASS;
			if (!(player instanceof ServerPlayerEntity sp)) return ActionResult.PASS;
			if (entity.getCommandTags().contains(MobSetup.TAG_SHOP)) {
				ShopScreenHandler.open(sp);
				return ActionResult.SUCCESS;
			}
			if (entity.getCommandTags().contains(MobSetup.TAG_TURRET_SHOP)) {
				TurretShopScreenHandler.open(sp);
				return ActionResult.SUCCESS;
			}
			return ActionResult.PASS;
		});

		// 코어 때리기
		AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
			if (world.isClient() || !(player instanceof ServerPlayerEntity sp)) return ActionResult.PASS;
			if (world.getBlockState(pos).isOf(CwBlocks.CASTLE_CORE)) {
				GameManager.onCoreHit(sp, pos);
			}
			return ActionResult.PASS;
		});

		// 성 보호: 서바이벌에서는 성 안의 블럭(특수 돌 제외)을 부술 수 없음
		PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
			if (player.isCreative()) return true;
			return !GameManager.isProtected(pos, state);
		});

		LOGGER.info("성 전쟁 모드 로드 완료");
	}
}
