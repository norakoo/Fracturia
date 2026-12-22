package com.norako.fracturia.client.entity.sift;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.entity.sift.EchoGolem;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

/**
 * Rendu de l'Echo Golem. Son orbe brille dans le noir grâce à la texture « _glowmask ».
 */
public final class EchoGolemRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<EchoGolem, R> {
	public EchoGolemRenderer(EntityRendererProvider.Context context) {
		super(context, new DefaultedEntityGeoModel<>(Fracturia.id("sift/echo_golem")));
		withRenderLayer(new AutoGlowingGeoLayer<>(this));
		shadowRadius = 0.7F;
	}
}
