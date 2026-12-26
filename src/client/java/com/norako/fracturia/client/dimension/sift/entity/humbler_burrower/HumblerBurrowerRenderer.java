package com.norako.fracturia.client.dimension.sift.entity.humbler_burrower;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.dimension.sift.entity.humbler_burrower.HumblerBurrower;
import com.norako.fracturia.dimension.sift.entity.humbler_burrower.HumblerBurrowerAction;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.Set;

/** Rendu du Humbler Burrower et de la terre qu'il remue. */
public final class HumblerBurrowerRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<HumblerBurrower, R> {
	private static final DataTicket<ClodShapes> CLODS = DataTicket.create("fracturia_humbler_burrower_clods", ClodShapes.class);
	private static final DataTicket<Tilt> TILT = DataTicket.create("fracturia_humbler_burrower_tilt", Tilt.class);
	/** Tout sauf sa nageoire. Sous terre, on ne le dessine pas : il dépasserait des parois minces. */
	private static final Set<String> BODY = Set.of("body", "flesh", "right_crest", "left_crest", "head", "face", "head_fin", "mouth", "right_iris", "left_iris",
		"rump", "rump_edge", "rump_fin", "tail", "tail_spikes", "right_arm", "right_shovel", "right_claws", "right_front_flipper", "right_back_flipper",
		"left_arm", "left_shovel", "left_claws", "left_front_flipper", "left_back_flipper");
	/** Le temps que son plongeon se termine. */
	private static final int HIDE_BODY = 6;
	/** Dans une paroi, il est plaqué contre elle, et sa nageoire est au milieu de sa boîte. */
	private static final float TO_WALL = 0.55F;
	private static final float TO_MIDDLE = 0.65F;
	/** Son corps, son sillon et ses gerbes débordent de sa boîte : on le dessine même quand il sort un peu de l'écran. */
	private static final double AROUND = 8.0;
	private static final float SHADOW = 1.3F;

	/**
	 * @param angle  son inclinaison, en degrés
	 * @param ahead  où il regarde, à l'horizontale
	 * @param hidden vrai quand son corps est entièrement sous terre
	 */
	private record Tilt(float angle, Vector3f ahead, boolean hidden) {
		private void apply(PoseStack poseStack) {
			float sin = Mth.sin(angle * Mth.DEG_TO_RAD);
			float wall = sin * Math.abs(sin);
			poseStack.translate(ahead.x * wall * TO_WALL, Math.abs(wall) * TO_MIDDLE, ahead.z * wall * TO_WALL);
			poseStack.rotateDegrees(Axis.of(new Vector3f(-ahead.z, 0.0F, ahead.x)), angle);
		}
	}

	public HumblerBurrowerRenderer(EntityRendererProvider.Context context) {
		super(context, new DefaultedEntityGeoModel<>(Fracturia.id("sift/humbler_burrower/humbler_burrower")));
		withScale(HumblerBurrower.SCALE);
		withRenderLayer(new BurrowerFinLayer<>(this));
	}

	@Override
	protected AABB getBoundingBoxForCulling(HumblerBurrower burrower, float partialTick) {
		return super.getBoundingBoxForCulling(burrower, partialTick).inflate(AROUND);
	}

	@Override
	public void addRenderData(HumblerBurrower burrower, Void unused, R state, float partialTick) {
		// Sous terre, il n'a pas d'ombre
		shadowRadius = burrower.isBuried() ? 0.0F : SHADOW;
		Vector3f ahead = Vec3.directionFromRotation(0.0F, Mth.rotLerp(partialTick, burrower.yBodyRotO, burrower.yBodyRot)).toVector3f();
		boolean hidden = burrower.action() == HumblerBurrowerAction.BURIED && burrower.actionTicks() > HIDE_BODY;
		state.addGeckolibData(TILT, new Tilt(burrower.tilt(partialTick), ahead, hidden));
		state.addGeckolibData(CLODS, ClodShapes.of(burrower.clods(), burrower.getPosition(partialTick), partialTick));
	}

	@Override
	public void submit(R state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		Tilt tilt = state.getOrDefaultGeckolibData(TILT, (Tilt) null);
		poseStack.pushPose();
		if (tilt != null) {
			tilt.apply(poseStack);
		}
		super.submit(state, poseStack, collector, camera);
		poseStack.popPose();
		ClodShapes clods = state.getOrDefaultGeckolibData(CLODS, (ClodShapes) null);
		if (clods != null) {
			clods.submit(poseStack, collector, state.lightCoords, camera.pos.subtract(state.x, state.y, state.z).toVector3f());
		}
	}

	/** Vrai si ce morceau est sous terre. */
	static boolean isHidden(GeoRenderState state, String bone) {
		Tilt tilt = state.getOrDefaultGeckolibData(TILT, (Tilt) null);
		return tilt != null && tilt.hidden && BODY.contains(bone);
	}

	@Override
	public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots snapshots) {
		super.adjustModelBonesForRender(pass, snapshots);
		for (String bone : BODY) {
			if (isHidden(pass.renderState(), bone)) {
				snapshots.ifPresent(bone, snapshot -> snapshot.skipRender(true));
			}
		}
	}

	/** Sa mort a sa propre animation : il ne bascule pas une seconde fois et ne rougit pas. */
	@Override
	protected float getDeathMaxRotation(GeoRenderState state) {
		return 0.0F;
	}

	@Override
	public int getPackedOverlay(HumblerBurrower burrower, Void unused, float u, float partialTick) {
		return burrower.isDeadOrDying() ? OverlayTexture.NO_OVERLAY : super.getPackedOverlay(burrower, unused, u, partialTick);
	}
}
