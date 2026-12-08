package com.aot.client;

import com.aot.AotMod;
import com.aot.entity.TitanEntity;
import com.aot.entity.TitanKind;
import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

/**
 * 임시 렌더러: 사람 모델(키 2블럭)을 거인 키만큼 키운다.
 * GPT 모델(GeckoLib)이 오면 GeoEntityRenderer 로 교체 예정.
 */
public class TitanRenderer extends BipedEntityRenderer<TitanEntity, BipedEntityModel<TitanEntity>> {
	private final TitanKind kind;
	private final Identifier texture;

	public TitanRenderer(EntityRendererFactory.Context ctx, TitanKind kind) {
		super(ctx, new BipedEntityModel<>(ctx.getPart(EntityModelLayers.PLAYER)), 0.5f);
		this.kind = kind;
		this.texture = AotMod.id("textures/entity/titan/" + kind.id + ".png");
		this.shadowRadius = kind.width * 0.6f;
	}

	@Override
	protected void scale(TitanEntity entity, MatrixStack matrices, float amount) {
		float s = kind.height / 2.0f;
		matrices.scale(s, s, s);
	}

	@Override
	public Identifier getTexture(TitanEntity entity) {
		return texture;
	}
}
