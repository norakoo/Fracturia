package com.norako.fracturia.client.dimension.sift.entity.stalker;

import com.geckolib.cache.model.GeoBone;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.PerBoneRender;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.client.dimension.sift.entity.scavenger.ModelLights;
import com.norako.fracturia.dimension.sift.entity.stalker.StalkerAfterimage;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3f;

import java.util.function.BiConsumer;

/** Une image spectrale du Stalker, figée dans son élan et presque transparente. De la première part un anneau bleu. */
public final class StalkerAfterimageRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<StalkerAfterimage, R> {
	private static final double RING_RADIUS = 1.9;

	public StalkerAfterimageRenderer(EntityRendererProvider.Context context) {
		super(context, new DefaultedEntityGeoModel<StalkerAfterimage>(Fracturia.id("sift/stalker/stalker")).withAltTexture(Fracturia.id("sift/stalker/stalker_afterimage")));
		StalkerRenderer.addClaws(this, RenderTypes::entityTranslucentCull);
		withRenderLayer(new RingLayer<>(this));
	}

	@Override
	protected AABB getBoundingBoxForCulling(StalkerAfterimage image, float partialTick) {
		return super.getBoundingBoxForCulling(image, partialTick).inflate(RING_RADIUS, 0.0, RING_RADIUS);
	}

	@Override
	public int getRenderColor(StalkerAfterimage image, Void unused, float partialTick) {
		return ARGB.white(image.alpha(partialTick));
	}

	@Override
	public RenderType getRenderType(R state, Identifier texture) {
		return RenderTypes.entityTranslucentEmissive(texture);
	}

	@Override
	public void addRenderData(StalkerAfterimage image, Void unused, R state, float partialTick) {
		state.lightCoords = LightCoordsUtil.FULL_BRIGHT;
	}

	private static final class RingLayer<R extends EntityRenderState & GeoRenderState> extends GeoRenderLayer<StalkerAfterimage, Void, R> {
		private static final DataTicket<Float> PROGRESS = DataTicket.create("fracturia_stalker_ring", Float.class);
		private static final Vector3f EAST = new Vector3f(1.0F, 0.0F, 0.0F);
		private static final Vector3f NORTH = new Vector3f(0.0F, 0.0F, -1.0F);

		private RingLayer(StalkerAfterimageRenderer<R> renderer) {
			super(renderer);
		}

		@Override
		public void addRenderData(StalkerAfterimage image, Void unused, R state, float partialTick) {
			state.addGeckolibData(PROGRESS, image.ring(partialTick));
		}

		@Override
		public void addPerBoneRender(RenderPassInfo<R> pass, BiConsumer<GeoBone, PerBoneRender<R>> consumer) {
			Float progress = pass.renderState().getGeckolibData(PROGRESS);
			if (progress == null || progress <= 0.0F || progress >= 1.0F || !pass.willRender()) {
				return;
			}
			float left = 1.0F - progress;
			float radius = (float) RING_RADIUS * (1.0F - (float) Math.exp(-4.0F * progress));
			ModelLights.on(pass, consumer, "root", (light, halo, bone) ->
				halo.ring(new Vector3f(0.0F, 0.03F, 0.0F), EAST, NORTH, radius, 0.11F * left, 0.14F, 36, 0.0F, StalkerColors.SPECTRAL, 0.9F * left));
		}
	}
}
