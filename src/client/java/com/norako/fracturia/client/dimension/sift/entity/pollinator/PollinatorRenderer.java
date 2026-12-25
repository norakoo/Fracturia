package com.norako.fracturia.client.dimension.sift.entity.pollinator;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.client.dimension.sift.entity.SiftersFlashLayer;
import com.norako.fracturia.dimension.sift.entity.pollinator.Pollinator;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

/** Rendu du Pollinator. Ses paupières font partie du modèle : les animations les sortent pour fermer les yeux. */
public final class PollinatorRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<Pollinator, R> {
	public PollinatorRenderer(EntityRendererProvider.Context context) {
		super(context, new DefaultedEntityGeoModel<>(Fracturia.id("sift/pollinator/pollinator")));
		withRenderLayer(new SiftersFlashLayer<>(this, "pollinator"));
		shadowRadius = 0.5F;
	}
}
