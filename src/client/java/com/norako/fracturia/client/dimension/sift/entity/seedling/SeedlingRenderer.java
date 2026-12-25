package com.norako.fracturia.client.dimension.sift.entity.seedling;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.client.dimension.sift.entity.SiftersFlashLayer;
import com.norako.fracturia.dimension.sift.entity.seedling.Seedling;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

/** Rendu du Seedling. Ses paupières font partie du modèle : les animations les sortent pour fermer les yeux. */
public final class SeedlingRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<Seedling, R> {
	public SeedlingRenderer(EntityRendererProvider.Context context) {
		super(context, new DefaultedEntityGeoModel<>(Fracturia.id("sift/seedling/seedling")));
		withRenderLayer(new SiftersFlashLayer<>(this, "seedling"));
		shadowRadius = 0.4F;
	}
}
