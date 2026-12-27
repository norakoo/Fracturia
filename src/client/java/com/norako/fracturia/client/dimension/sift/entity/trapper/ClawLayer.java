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

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * Les griffes d'un Sculker, qui n'ont pas d'épaisseur. Le modèle n'a que leurs os : on les dessine ici
 * pour que leurs deux côtés reçoivent la même lumière.
 */
public final class ClawLayer<T extends GeoAnimatable, R extends GeoRenderState> extends GeoRenderLayer<T, Void, R> {
	/**
	 * Les griffes d'une espèce. Les mesures sont en pixels.
	 *
	 * @param plain    les os qui portent la texture telle quelle
	 * @param mirrored les os qui la portent à l'envers
	 * @param width    largeur de ce qui pend sous chaque os
	 * @param u        coin de la griffe sur la texture
	 */
	public record Claws(List<String> plain, List<String> mirrored, float width, float height, float u, float v, float textureWidth, float textureHeight) {
	}

	private static final Claws TRAPPER = new Claws(List.of("right_claws"), List.of("left_claws"), 10.0F, 4.0F, 10.0F, 36.0F, 64.0F, 64.0F);

	private final Claws claws;
	private final Function<Identifier, RenderType> renderType;

	ClawLayer(GeoRenderer<T, Void, R> renderer, Function<Identifier, RenderType> renderType) {
		this(renderer, renderType, TRAPPER);
	}

	public ClawLayer(GeoRenderer<T, Void, R> renderer, Function<Identifier, RenderType> renderType, Claws claws) {
		super(renderer);
		this.claws = claws;
		this.renderType = renderType;
	}

	@Override
	public void addPerBoneRender(RenderPassInfo<R> pass, BiConsumer<GeoBone, PerBoneRender<R>> consumer) {
		if (pass.willRender()) {
			claws.plain.forEach(name -> add(pass, consumer, name, false));
			claws.mirrored.forEach(name -> add(pass, consumer, name, true));
		}
	}

	private void add(RenderPassInfo<R> pass, BiConsumer<GeoBone, PerBoneRender<R>> consumer, String name, boolean mirrored) {
		pass.model().getBone(name).ifPresent(bone -> consumer.accept(bone, (posed, unused, collector) -> submit(posed, collector, mirrored)));
	}

	private void submit(RenderPassInfo<R> pass, SubmitNodeCollector collector, boolean mirrored) {
		// Une normale qui pointe toujours vers le ciel, quelle que soit la pose : les griffes restent claires
		Vector3f up = pass.getModelRenderMatrixPose().transformNormal(0.0F, 1.0F, 0.0F, new Vector3f());
		int light = pass.packedLight();
		int overlay = pass.packedOverlay();
		int color = pass.renderColor();
		RenderType type = renderType.apply(getTextureResource(pass.renderState()));
		collector.submitCustomGeometry(pass.poseStack(), type, (pose, buffer) -> {
			Corners corners = new Corners(pose, buffer, claws, mirrored, up, light, overlay, color);
			corners.add(false, false).add(true, false).add(true, true).add(false, true);
			corners.add(false, true).add(true, true).add(true, false).add(false, false);
		});
	}

	private record Corners(PoseStack.Pose pose, VertexConsumer buffer, Claws claws, boolean mirrored, Vector3f up, int light, int overlay, int color) {
		private Corners add(boolean east, boolean bottom) {
			float x = east ? claws.width / 2.0F : -claws.width / 2.0F;
			float down = bottom ? claws.height : 0.0F;
			buffer.addVertex(pose, x / 16.0F, -down / 16.0F, 0.0F)
				.setColor(color)
				.setUv((claws.u + (east == mirrored ? claws.width : 0.0F)) / claws.textureWidth, (claws.v + down) / claws.textureHeight)
				.setOverlay(overlay).setLight(light)
				.setNormal(up.x, up.y, up.z);
			return this;
		}
	}
}
