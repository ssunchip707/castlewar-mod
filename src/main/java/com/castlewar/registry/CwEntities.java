package com.castlewar.registry;

import com.castlewar.CastleWar;
import com.castlewar.mob.CwFireballEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public class CwEntities {
	public static final EntityType<CwFireballEntity> FIREBALL = Registry.register(Registries.ENTITY_TYPE, CastleWar.id("fireball"),
			EntityType.Builder.<CwFireballEntity>create(CwFireballEntity::new, SpawnGroup.MISC)
					.dimensions(1.0f, 1.0f).maxTrackingRange(4).trackingTickInterval(10).build("castlewar:fireball"));

	public static void init() {}
}
