package com.norako.fracturia.client.dimension.sift.entity.sentinel;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.client.dimension.sift.entity.SiftersFlashLayer;
import com.norako.fracturia.dimension.sift.entity.sentinel.Sentinel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

/** Rendu du Sentinel. Chacune de ses feuilles est une pièce à part : elle disparaît quand elle s'envole, puis repousse. */
public final class SentinelRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<Sentinel, R> {
	public SentinelRenderer(EntityRendererProvider.Context context) {
		super(context, new DefaultedEntityGeoModel<>(Fracturia.id("sift/sentinel/sentinel")));
		withRenderLayer(new SiftersFlashLayer<>(this, "sentinel"));
		shadowRadius = 0.6F;
	}
}
