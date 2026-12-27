package com.norako.fracturia.client.dimension.sift.entity.humbler_imago;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.dimension.sift.entity.humbler_imago.CarapaceTurret;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

/** Rendu d'une tourelle carapace. */
public final class CarapaceTurretRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<CarapaceTurret, R> {
	public CarapaceTurretRenderer(EntityRendererProvider.Context context) {
		super(context, new DefaultedEntityGeoModel<>(Fracturia.id("sift/humbler_imago/carapace_turret")));
		withScale(CarapaceTurret.SCALE);
		shadowRadius = 0.8F;
	}

	/** Elle a sa propre animation de mort. */
	@Override
	protected float getDeathMaxRotation(GeoRenderState state) {
		return 0.0F;
	}
}
