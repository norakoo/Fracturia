package com.norako.fracturia.client.dimension.sift.entity.humbler_imago;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.client.dimension.sift.entity.humbler_burrower.ClodShapes;
import com.norako.fracturia.dimension.sift.entity.humbler_imago.HumblerImago;
import com.norako.fracturia.dimension.sift.entity.humbler_imago.HumblerImagoAction;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/** Rendu de l'Humbler Imago, de la terre qu'il remue et des lumières de ses attaques. */
public final class HumblerImagoRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<HumblerImago, R> {
	private static final DataTicket<ClodShapes> CLODS = DataTicket.create("fracturia_humbler_imago_clods", ClodShapes.class);
	private static final DataTicket<ImagoEffects> EFFECTS = DataTicket.create("fracturia_humbler_imago_effects", ImagoEffects.class);
	private static final DataTicket<Look> LOOK = DataTicket.create("fracturia_humbler_imago_look", Look.class);
	/** Ses pattes et ses effets débordent très loin de sa boîte. */
	private static final double AROUND = 16.0;

	/** Quand il guette, le devant de son corps suit sa cible du regard : chaque morceau prend sa part de l'angle. */
	private static final String[] NECK = {"chest", "neck", "head"};
	private static final float[] SHARES = {0.36F, 0.3F, 0.34F};

	/**
	 * @param angle  de combien il regarde de côté, en radians
	 * @param hidden vrai quand la terre l'a recouvert
	 */
	private record Look(float angle, boolean hidden) {
	}

	public HumblerImagoRenderer(EntityRendererProvider.Context context) {
		super(context, new DefaultedEntityGeoModel<>(Fracturia.id("sift/humbler_imago/humbler_imago")));
		withScale(HumblerImago.SCALE);
		shadowRadius = 0.0F;
	}

	@Override
	protected AABB getBoundingBoxForCulling(HumblerImago imago, float partialTick) {
		return super.getBoundingBoxForCulling(imago, partialTick).inflate(AROUND);
	}

	@Override
	public void addRenderData(HumblerImago imago, Void unused, R state, float partialTick) {
		float aside = Mth.wrapDegrees(Mth.rotLerp(partialTick, imago.yHeadRotO, imago.yHeadRot) - Mth.rotLerp(partialTick, imago.yBodyRotO, imago.yBodyRot));
		boolean hidden = imago.action() == HumblerImagoAction.DEATH && imago.actionTicks() >= HumblerImago.DEATH_HIDDEN;
		state.addGeckolibData(LOOK, new Look(aside * Mth.DEG_TO_RAD, hidden));
		state.addGeckolibData(CLODS, ClodShapes.of(imago.dirt().clods(), imago.getPosition(partialTick), partialTick));
		state.addGeckolibData(EFFECTS, ImagoEffects.of(imago, partialTick));
	}

	@Override
	public void submit(R state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		super.submit(state, poseStack, collector, camera);
		ClodShapes clods = state.getOrDefaultGeckolibData(CLODS, (ClodShapes) null);
		if (clods != null) {
			clods.submit(poseStack, collector, state.lightCoords, camera.pos.subtract(state.x, state.y, state.z).toVector3f());
		}
		ImagoEffects effects = state.getOrDefaultGeckolibData(EFFECTS, (ImagoEffects) null);
		if (effects != null) {
			effects.submit(poseStack, collector.order(1));
		}
	}

	@Override
	public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots snapshots) {
		super.adjustModelBonesForRender(pass, snapshots);
		Look look = pass.renderState().getOrDefaultGeckolibData(LOOK, (Look) null);
		if (look == null) {
			return;
		}
		if (look.hidden) {
			snapshots.ifPresent("root", snapshot -> snapshot.skipRender(true).skipChildrenRender(true));
			return;
		}
		for (int i = 0; i < NECK.length; i++) {
			float share = look.angle * SHARES[i];
			snapshots.ifPresent(NECK[i], snapshot -> snapshot.setRotY(snapshot.getRotY() - share));
		}
	}

	/** Sa mort a sa propre animation : il ne bascule pas une seconde fois et ne rougit pas. */
	@Override
	protected float getDeathMaxRotation(GeoRenderState state) {
		return 0.0F;
	}

	@Override
	public int getPackedOverlay(HumblerImago imago, Void unused, float u, float partialTick) {
		return imago.isDeadOrDying() ? OverlayTexture.NO_OVERLAY : super.getPackedOverlay(imago, unused, u, partialTick);
	}
}
