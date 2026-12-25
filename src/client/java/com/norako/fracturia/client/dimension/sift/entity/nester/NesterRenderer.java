package com.norako.fracturia.client.dimension.sift.entity.nester;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.client.dimension.sift.entity.SiftersFlashLayer;
import com.norako.fracturia.dimension.sift.entity.nester.Nester;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

/** Rendu du Nester. Ses yeux sont des pièces à part : les animations les aplatissent pour cligner. */
public final class NesterRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<Nester, R> {
	public NesterRenderer(EntityRendererProvider.Context context) {
		super(context, new DefaultedEntityGeoModel<>(Fracturia.id("sift/nester/nester")));
		withRenderLayer(new SiftersFlashLayer<>(this, "nester"));
		shadowRadius = 0.6F;
	}
}
