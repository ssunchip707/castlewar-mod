package com.aot.client;

import com.aot.AotMod;
import com.aot.entity.TitanEntity;
import com.aot.entity.TitanKind;
import net.minecraft.client.render.entity.EntityRendererFactory;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * 직접 만든 거인 모델 렌더러.
 * 파일: geo/entity/titan/&lt;id&gt;.geo.json, animations/entity/titan/&lt;id&gt;.animation.json, textures/entity/titan/&lt;id&gt;.png
 * 머리는 바라보는 방향으로 돌아감 ("head" 뼈).
 */
public class TitanGeoRenderer extends GeoEntityRenderer<TitanEntity> {
	public TitanGeoRenderer(EntityRendererFactory.Context ctx, TitanKind kind) {
		super(ctx, new DefaultedEntityGeoModel<>(AotMod.id("titan/" + kind.id), true));
		withScale(kind.height / kind.modelHeight());
		this.shadowRadius = kind.width * 0.6f;
	}
}
