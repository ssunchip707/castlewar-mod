package com.aot.registry;

import com.aot.AotMod;
import com.aot.entity.TitanEntity;
import com.aot.entity.TitanKind;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

public class AotEntities {
	private static final Map<TitanKind, EntityType<TitanEntity>> TYPES = new EnumMap<>(TitanKind.class);
	private static final Map<EntityType<?>, TitanKind> KINDS = new HashMap<>();

	public static void init() {
		for (TitanKind k : TitanKind.values()) {
			EntityType<TitanEntity> type = Registry.register(Registries.ENTITY_TYPE, AotMod.id(k.id),
					EntityType.Builder.<TitanEntity>create(TitanEntity::new, SpawnGroup.MONSTER)
							.dimensions(k.width, k.height)
							.maxTrackingRange(k.height > 20 ? 32 : 16)
							.build(AotMod.MOD_ID + ":" + k.id));
			TYPES.put(k, type);
			KINDS.put(type, k);
			FabricDefaultAttributeRegistry.register(type, TitanEntity.createAttributes(k));
		}
	}

	public static EntityType<TitanEntity> type(TitanKind k) {
		return TYPES.get(k);
	}

	public static TitanKind kindOf(EntityType<?> type) {
		return KINDS.get(type);
	}
}
