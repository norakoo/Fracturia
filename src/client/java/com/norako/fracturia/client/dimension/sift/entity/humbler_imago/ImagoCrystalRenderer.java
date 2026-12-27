package com.norako.fracturia.client.dimension.sift.entity.humbler_imago;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.client.dimension.sift.entity.harmonizer.LightShapes;
import com.norako.fracturia.dimension.sift.entity.humbler_imago.HumblerImago;
import com.norako.fracturia.dimension.sift.entity.humbler_imago.ImagoCrystal;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.LightCoordsUtil;
import org.joml.Vector3f;

/** Rendu d'un cristal de feu. Sa lueur grandit quand il est sur le point d'éclater. */
public final class ImagoCrystalRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<ImagoCrystal, R> {
	private static final DataTicket<Float> CHARGE = DataTicket.create("fracturia_imago_crystal_charge", Float.class);

	public ImagoCrystalRenderer(EntityRendererProvider.Context context) {
		super(context, new DefaultedEntityGeoModel<>(Fracturia.id("sift/humbler_imago/imago_crystal")));
		withScale(HumblerImago.SCALE);
	}

	@Override
	public void addRenderData(ImagoCrystal crystal, Void unused, R state, float partialTick) {
		state.addGeckolibData(CHARGE, crystal.charge(partialTick));
		state.lightCoords = LightCoordsUtil.FULL_BRIGHT;
	}

	@Override
	public void submit(R state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		super.submit(state, poseStack, collector, camera);
		float charge = state.getOrDefaultGeckolibData(CHARGE, 0.0F);
		LightShapes glow = new LightShapes();
		glow.ball(new Vector3f(0.0F, 1.0F, 0.0F), 1.1F + 0.6F * charge, ImagoColors.FIRE[1], 0.16F + 0.4F * charge);
		glow.submit(poseStack, collector.order(1));
	}
}
