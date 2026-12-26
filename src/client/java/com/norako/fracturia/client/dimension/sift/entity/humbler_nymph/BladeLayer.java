package com.norako.fracturia.client.dimension.sift.entity.humbler_nymph;

import com.geckolib.cache.model.GeoBone;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.PerBoneRender;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.norako.fracturia.dimension.sift.entity.humbler_nymph.HumblerNymph;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import org.joml.Vector3f;

import java.util.function.BiConsumer;

/**
 * Les bras et les lames du Humbler Nymph, qui n'ont pas d'épaisseur. Le modèle n'a que leurs os : on les dessine ici
 * pour que leurs deux côtés reçoivent la même lumière.
 */
final class BladeLayer<R extends EntityRenderState & GeoRenderState> extends GeoRenderLayer<HumblerNymph, Void, R> {
	private static final float TEXTURE_SIZE = 128.0F;

	/** Un morceau plat, en pixels. Il pend sous son os, sur une hauteur height, de front à back. */
	private record Flat(float front, float back, float height, float u, float v) {
	}

	private static final Flat ARM = new Flat(-1.5F, 1.5F, 20.0F, 36.0F, 44.0F);
	private static final Flat BLADE = new Flat(-8.5F, 18.5F, 14.0F, 44.0F, 44.0F);

	BladeLayer(HumblerNymphRenderer<R> renderer) {
		super(renderer);
	}

	@Override
	public void addPerBoneRender(RenderPassInfo<R> pass, BiConsumer<GeoBone, PerBoneRender<R>> consumer) {
		if (pass.willRender()) {
			add(pass, consumer, "right_arm", ARM);
			add(pass, consumer, "left_arm", ARM);
			add(pass, consumer, "right_blade", BLADE);
			add(pass, consumer, "left_blade", BLADE);
		}
	}

	private void add(RenderPassInfo<R> pass, BiConsumer<GeoBone, PerBoneRender<R>> consumer, String bone, Flat flat) {
		pass.model().getBone(bone).ifPresent(found -> consumer.accept(found, (posed, unused, collector) -> submit(posed, collector, flat)));
	}

	private void submit(RenderPassInfo<R> pass, SubmitNodeCollector collector, Flat flat) {
		// Une normale qui pointe toujours vers le ciel, quelle que soit la pose : les lames restent claires
		Vector3f up = pass.getModelRenderMatrixPose().transformNormal(0.0F, 1.0F, 0.0F, new Vector3f());
		int light = pass.packedLight();
		int overlay = pass.packedOverlay();
		int color = pass.renderColor();
		RenderType type = RenderTypes.entityCutoutCull(getTextureResource(pass.renderState()));
		collector.submitCustomGeometry(pass.poseStack(), type, (pose, buffer) -> {
			Corners corners = new Corners(pose, buffer, flat, up, light, overlay, color);
			corners.add(false, false).add(true, false).add(true, true).add(false, true);
			corners.add(false, true).add(true, true).add(true, false).add(false, false);
		});
	}

	private record Corners(PoseStack.Pose pose, VertexConsumer buffer, Flat flat, Vector3f up, int light, int overlay, int color) {
		private Corners add(boolean back, boolean bottom) {
			float z = back ? flat.back : flat.front;
			float down = bottom ? flat.height : 0.0F;
			buffer.addVertex(pose, 0.0F, -down / 16.0F, z / 16.0F)
				.setColor(color)
				.setUv((flat.u + z - flat.front) / TEXTURE_SIZE, (flat.v + down) / TEXTURE_SIZE)
				.setOverlay(overlay).setLight(light)
				.setNormal(up.x, up.y, up.z);
			return this;
		}
	}
}
