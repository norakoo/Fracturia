package com.norako.fracturia.client.dimension.sift.entity.echo_golem;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.dimension.sift.entity.echo_golem.EchoGolem;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

/**
 * Rendu de l'Echo Golem. Son orbe brille dans le noir grâce à la texture « _glowmask ».
 */
public final class EchoGolemRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<EchoGolem, R> {
	/** Le modèle mesure 42 pixels : on l'agrandit pour atteindre 3 blocs (48 pixels). */
	private static final float SCALE = 48.0F / 42.0F;

	public EchoGolemRenderer(EntityRendererProvider.Context context) {
		super(context, new DefaultedEntityGeoModel<>(Fracturia.id("sift/echo_golem/echo_golem")));
		withScale(SCALE);
		withRenderLayer(new AutoGlowingGeoLayer<>(this));
		shadowRadius = 0.7F;
	}
}
