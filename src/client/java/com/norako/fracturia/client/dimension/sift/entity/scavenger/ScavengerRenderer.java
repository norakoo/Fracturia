package com.norako.fracturia.client.dimension.sift.entity.scavenger;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.dimension.sift.entity.scavenger.Scavenger;
import com.norako.fracturia.dimension.sift.entity.scavenger.ScavengerAction;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.phys.AABB;

/** Rendu du Scavenger. Ses iris glissent dans ses yeux, et ses mains s'allument quand il lance ses âmes. */
public final class ScavengerRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<Scavenger, R> {
	/** Les âmes qui se rassemblent dans ses mains viennent de loin, en blocs. */
	private static final double GATHER = 1.5;

	public ScavengerRenderer(EntityRendererProvider.Context context) {
		super(context, new DefaultedEntityGeoModel<>(Fracturia.id("sift/scavenger/scavenger")));
		withRenderLayer(new ScavengerLightLayer<>(this));
		shadowRadius = 0.7F;
	}

	@Override
	protected AABB getBoundingBoxForCulling(Scavenger scavenger, float partialTick) {
		AABB box = super.getBoundingBoxForCulling(scavenger, partialTick);
		return scavenger.action() == ScavengerAction.NONE ? box : box.inflate(GATHER);
	}
}
