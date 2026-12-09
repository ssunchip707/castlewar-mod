package com.aot.client;

import com.aot.AotMod;
import com.aot.entity.TitanEntity;
import com.aot.entity.TitanKind;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * 직접 만든 거인 모델 렌더러.
 * 파일: geo/entity/titan/&lt;id&gt;.geo.json, animations/entity/titan/&lt;id&gt;.animation.json, textures/entity/titan/&lt;id&gt;.png
 * 머리는 바라보는 방향으로 돌아감 ("head" 뼈).
 *
 * 텍스처에 애니메식 명암(셀 셰이딩)이 이미 구워져 있으므로, 마크 기본 면 밝기(옆면 50%, 아랫면 40%)를 끄고
 * 모든 면을 위쪽 법선으로 그려 고르게 밝힌다. 그래야 계단 모양 블럭 면이 얼룩지지 않고 매끈한 그림처럼 보인다.
 * (낮/밤, 그늘 같은 주변 밝기는 그대로 적용됨)
 */
public class TitanGeoRenderer extends GeoEntityRenderer<TitanEntity> {
	private static final Vector3f FLAT_NORMAL = new Vector3f(0, 1, 0);

	public TitanGeoRenderer(EntityRendererFactory.Context ctx, TitanKind kind) {
		super(ctx, new DefaultedEntityGeoModel<>(AotMod.id("titan/" + kind.id), true));
		withScale(kind.height / kind.modelHeight());
		this.shadowRadius = kind.width * 0.6f;
	}

	@Override
	public void createVerticesOfQuad(GeoQuad quad, Matrix4f poseState, Vector3f normal, VertexConsumer buffer,
									 int packedLight, int packedOverlay, int colour) {
		super.createVerticesOfQuad(quad, poseState, FLAT_NORMAL, buffer, packedLight, packedOverlay, colour);
	}
}
