package com.norako.fracturia.client.dimension.sift.entity.sprout;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.client.dimension.sift.entity.SiftersFlashLayer;
import com.norako.fracturia.dimension.sift.entity.sprout.LifeBeam;
import com.norako.fracturia.dimension.sift.entity.sprout.Sprout;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.AABB;

/** Rendu du Sprout et de son faisceau. Pendant le lien de vie, il passe par toutes les couleurs de l'ichor. */
public final class SproutRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<Sprout, R> {
	private static final DataTicket<LifeBeam.Shape> BEAM = DataTicket.create("fracturia_life_beam", LifeBeam.Shape.class);

	public SproutRenderer(EntityRendererProvider.Context context) {
		super(context, new DefaultedEntityGeoModel<>(Fracturia.id("sift/sprout/sprout")));
		withRenderLayer(new IchorFlash<>(this));
		shadowRadius = 0.6F;
	}

	/** Le faisceau reste visible même quand le Sprout sort de l'écran. */
	@Override
	public boolean shouldRender(Sprout sprout, Frustum frustum, double x, double y, double z, float partialTick) {
		if (super.shouldRender(sprout, frustum, x, y, z, partialTick)) {
			return true;
		}
		if (!sprout.beam().isVisible()) {
			return false;
		}
		LifeBeam.Shape beam = sprout.beam().shape(sprout, partialTick);
		return frustum.isVisible(new AABB(beam.start(), beam.end()).move(sprout.position()));
	}

	@Override
	public void addRenderData(Sprout sprout, Void unused, R state, float partialTick) {
		if (sprout.beam().isVisible()) {
			state.addGeckolibData(BEAM, sprout.beam().shape(sprout, partialTick));
		}
	}

	@Override
	public void submit(R state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		super.submit(state, poseStack, collector, camera);
		LifeBeam.Shape beam = state.getOrDefaultGeckolibData(BEAM, (LifeBeam.Shape) null);
		if (beam != null) {
			LifeBeamRenderer.submit(beam, poseStack, collector);
		}
	}

	private static final class IchorFlash<R extends EntityRenderState & GeoRenderState> extends SiftersFlashLayer<Sprout, R> {
		private static final float COLOR_TICKS = 32.0F;
		private static final float ALPHA = 0.6F;

		private IchorFlash(SproutRenderer<R> renderer) {
			super(renderer, "sprout");
		}

		@Override
		protected int flash(Sprout sprout, float partialTick) {
			return sprout.action().isLinking()
				? ARGB.color(ALPHA, IchorColors.at((sprout.tickCount + partialTick) / COLOR_TICKS))
				: super.flash(sprout, partialTick);
		}
	}
}
