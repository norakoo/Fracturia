package com.norako.fracturia.client.dimension.sift.entity.harmonizer;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.client.dimension.sift.entity.SiftersFlashLayer;
import com.norako.fracturia.client.dimension.sift.entity.sprout.IchorColors;
import com.norako.fracturia.client.dimension.sift.entity.sprout.LifeBeamRenderer;
import com.norako.fracturia.dimension.sift.entity.harmonizer.Harmonizer;
import com.norako.fracturia.dimension.sift.entity.harmonizer.HarmonizerAction;
import com.norako.fracturia.dimension.sift.entity.sprout.LifeBeam;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Rendu de l'Harmonizer, de ses faisceaux et des effets de ses attaques. */
public final class HarmonizerRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<Harmonizer, R> {
	/** @param beams ses faisceaux visibles */
	private record Show(HarmonizerEffects.State effects, List<LifeBeam.Shape> beams) {
	}

	private static final DataTicket<Show> SHOW = DataTicket.create("fracturia_harmonizer_show", Show.class);
	/** Ses effets débordent de lui : on le dessine même quand il sort un peu de l'écran. */
	private static final double EFFECTS_RANGE = 14.0;

	public HarmonizerRenderer(EntityRendererProvider.Context context) {
		super(context, new DefaultedEntityGeoModel<>(Fracturia.id("sift/harmonizer/harmonizer")));
		withScale(Harmonizer.SCALE);
		withRenderLayer(new HarmonizerEyeLayer<>(this));
		withRenderLayer(new Flash<>(this));
		shadowRadius = 1.0F;
	}

	@Override
	public boolean shouldRender(Harmonizer harmonizer, Frustum frustum, double x, double y, double z, float partialTick) {
		if (super.shouldRender(harmonizer, frustum, x, y, z, partialTick)) {
			return true;
		}
		boolean busy = harmonizer.action() != HarmonizerAction.NONE || !harmonizer.beams(partialTick).isEmpty();
		return busy && frustum.isVisible(harmonizer.getBoundingBox().inflate(EFFECTS_RANGE));
	}

	@Override
	public void addRenderData(Harmonizer harmonizer, Void unused, R state, float partialTick) {
		Vec3 feet = harmonizer.getPosition(partialTick);
		List<LifeBeam.Shape> beams = harmonizer.beams(partialTick);
		state.addGeckolibData(SHOW, new Show(new HarmonizerEffects.State(
			harmonizer.action(), harmonizer.actionTicks() + partialTick, harmonizer.tickCount + partialTick,
			Mth.rotLerp(partialTick, harmonizer.yBodyRotO, harmonizer.yBodyRot), (float) (harmonizer.groundHeight() - feet.y),
			harmonizer.rifts().stream().map(rift -> rift.subtract(feet)).toList(),
			!beams.isEmpty(), beams.isEmpty() ? harmonizer.beamHeight() : (float) beams.getFirst().start().y), beams));
	}

	@Override
	public void submit(R state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		super.submit(state, poseStack, collector, camera);
		Show show = state.getOrDefaultGeckolibData(SHOW, (Show) null);
		if (show != null) {
			show.beams.forEach(beam -> LifeBeamRenderer.submit(beam, poseStack, collector));
			HarmonizerEffects.submit(show.effects, poseStack, collector);
		}
	}

	/** Sa mort a sa propre animation : il ne bascule pas sur le côté et ne rougit pas. */
	@Override
	protected float getDeathMaxRotation(GeoRenderState state) {
		return 0.0F;
	}

	@Override
	public int getPackedOverlay(Harmonizer harmonizer, Void unused, float u, float partialTick) {
		return harmonizer.isDeadOrDying() ? OverlayTexture.NO_OVERLAY : super.getPackedOverlay(harmonizer, unused, u, partialTick);
	}

	/** Il passe par toutes les couleurs de l'ichor quand il lie, et devient tout clair avant d'éclater. */
	private static final class Flash<R extends EntityRenderState & GeoRenderState> extends SiftersFlashLayer<Harmonizer, R> {
		private static final float COLOR_TICKS = 32.0F;
		private static final float ALPHA = 0.45F;
		private static final int DEATH = 0xEBBEFF;
		private static final float DEATH_START = 86.0F;
		private static final float DEATH_END = 96.0F;

		private Flash(HarmonizerRenderer<R> renderer) {
			super(renderer, "harmonizer");
		}

		@Override
		protected int flash(Harmonizer harmonizer, float partialTick) {
			if (harmonizer.action() == HarmonizerAction.DEATH) {
				float bright = Mth.clamp((harmonizer.actionTicks() + partialTick - DEATH_START) / (DEATH_END - DEATH_START), 0.0F, 1.0F);
				return bright > 0.0F ? ARGB.color(bright, DEATH) : NONE;
			}
			return harmonizer.action().isLinking()
				? ARGB.color(ALPHA, IchorColors.at((harmonizer.tickCount + partialTick) / COLOR_TICKS))
				: super.flash(harmonizer, partialTick);
		}
	}
}
