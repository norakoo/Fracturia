package com.norako.fracturia.client.dimension.sift.entity.humbler_burrower;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.dimension.sift.entity.humbler_burrower.HumblerBurrower;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.AABB;

/** Rendu du Humbler Burrower et de la terre qu'il remue. */
public final class HumblerBurrowerRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<HumblerBurrower, R> {
	private static final DataTicket<ClodShapes> CLODS = DataTicket.create("fracturia_humbler_burrower_clods", ClodShapes.class);
	/** Son corps, son sillon et ses gerbes débordent de sa boîte : on le dessine même quand il sort un peu de l'écran. */
	private static final double AROUND = 8.0;
	private static final float SHADOW = 1.3F;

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
		state.addGeckolibData(CLODS, ClodShapes.of(burrower.clods(), burrower.getPosition(partialTick), partialTick));
	}

	@Override
	public void submit(R state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		super.submit(state, poseStack, collector, camera);
		ClodShapes clods = state.getOrDefaultGeckolibData(CLODS, (ClodShapes) null);
		if (clods != null) {
			clods.submit(poseStack, collector, state.lightCoords, camera.pos.subtract(state.x, state.y, state.z).toVector3f());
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
