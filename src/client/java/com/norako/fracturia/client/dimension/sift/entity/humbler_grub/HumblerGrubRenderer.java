package com.norako.fracturia.client.dimension.sift.entity.humbler_grub;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.dimension.sift.entity.humbler_grub.HumblerGrub;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

/** Rendu du Humbler Grub. Ses iris glissent dans ses yeux. */
public final class HumblerGrubRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<HumblerGrub, R> {
	public HumblerGrubRenderer(EntityRendererProvider.Context context) {
		super(context, new DefaultedEntityGeoModel<>(Fracturia.id("sift/humbler_grub/humbler_grub")));
		shadowRadius = 0.55F;
	}
}
