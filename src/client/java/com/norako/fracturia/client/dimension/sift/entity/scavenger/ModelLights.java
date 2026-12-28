package com.norako.fracturia.client.dimension.sift.entity.scavenger;

import com.geckolib.cache.model.GeoBone;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.PerBoneRender;
import com.geckolib.renderer.base.RenderPassInfo;
import com.norako.fracturia.client.dimension.sift.entity.harmonizer.LightShapes;
import org.joml.Matrix4f;

import java.util.function.BiConsumer;

/** Accroche des lumières à un os d'un modèle animé. */
public final class ModelLights {
	private ModelLights() {
	}

	@FunctionalInterface
	public interface Drawing {
		/** @param bone passe d'un point de l'os, en blocs, au même point du modèle entier */
		void draw(LightShapes light, LightShapes halo, Matrix4f bone);
	}

	/** Dessine dans le repère du modèle entier, à l'endroit où l'os se trouve dans cette pose. */
	public static <R extends GeoRenderState> void on(RenderPassInfo<R> pass, BiConsumer<GeoBone, PerBoneRender<R>> consumer, String name, Drawing drawing) {
		pass.model().getBone(name).ifPresent(found -> consumer.accept(found, (posed, unused, collector) -> {
			Matrix4f bone = new Matrix4f(posed.getModelRenderMatrixState()).invert().mul(posed.poseStack().last().pose());
			LightShapes light = new LightShapes();
			LightShapes halo = new LightShapes();
			drawing.draw(light, halo, bone);
			posed.poseStack().pushPose();
			posed.poseStack().last().set(posed.getModelRenderMatrixPose());
			light.submit(posed.poseStack(), collector.order(1));
			halo.submit(posed.poseStack(), collector.order(2));
			posed.poseStack().popPose();
		}));
	}
}
