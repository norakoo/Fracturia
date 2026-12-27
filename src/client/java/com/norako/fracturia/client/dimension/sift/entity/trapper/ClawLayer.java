package com.norako.fracturia.client.dimension.sift.entity.trapper;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.PerBoneRender;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import org.joml.Vector3f;

import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * Les griffes du Trapper, qui n'ont pas d'épaisseur. Le modèle n'a que leurs os : on les dessine ici
 * pour que leurs deux côtés reçoivent la même lumière.
 */
final class ClawLayer<T extends GeoAnimatable, R extends GeoRenderState> extends GeoRenderLayer<T, Void, R> {
	private static final float TEXTURE_SIZE = 64.0F;
	/** Les griffes d'une main, en pixels : elles pendent sous leur os. */
	private static final float WIDTH = 10.0F;
	private static final float HEIGHT = 4.0F;
	private static final float U = 10.0F;
	private static final float V = 36.0F;

	private final Function<Identifier, RenderType> renderType;

	ClawLayer(GeoRenderer<T, Void, R> renderer, Function<Identifier, RenderType> renderType) {
		super(renderer);
		this.renderType = renderType;
	}

	@Override
	public void addPerBoneRender(RenderPassInfo<R> pass, BiConsumer<GeoBone, PerBoneRender<R>> consumer) {
		if (pass.willRender()) {
			pass.model().getBone("right_claws").ifPresent(bone -> consumer.accept(bone, (posed, unused, collector) -> submit(posed, collector, false)));
			pass.model().getBone("left_claws").ifPresent(bone -> consumer.accept(bone, (posed, unused, collector) -> submit(posed, collector, true)));
		}
	}

	private void submit(RenderPassInfo<R> pass, SubmitNodeCollector collector, boolean mirrored) {
		// Une normale qui pointe toujours vers le ciel, quelle que soit la pose : les griffes restent claires
		Vector3f up = pass.getModelRenderMatrixPose().transformNormal(0.0F, 1.0F, 0.0F, new Vector3f());
		int light = pass.packedLight();
		int overlay = pass.packedOverlay();
		int color = pass.renderColor();
		RenderType type = renderType.apply(getTextureResource(pass.renderState()));
		collector.submitCustomGeometry(pass.poseStack(), type, (pose, buffer) -> {
			Corners corners = new Corners(pose, buffer, mirrored, up, light, overlay, color);
			corners.add(false, false).add(true, false).add(true, true).add(false, true);
			corners.add(false, true).add(true, true).add(true, false).add(false, false);
		});
	}

	private record Corners(PoseStack.Pose pose, VertexConsumer buffer, boolean mirrored, Vector3f up, int light, int overlay, int color) {
		private Corners add(boolean east, boolean bottom) {
			float x = east ? WIDTH / 2.0F : -WIDTH / 2.0F;
			float down = bottom ? HEIGHT : 0.0F;
			buffer.addVertex(pose, x / 16.0F, -down / 16.0F, 0.0F)
				.setColor(color)
				.setUv((U + (east == mirrored ? WIDTH : 0.0F)) / TEXTURE_SIZE, (V + down) / TEXTURE_SIZE)
				.setOverlay(overlay).setLight(light)
				.setNormal(up.x, up.y, up.z);
			return this;
		}
	}
}
