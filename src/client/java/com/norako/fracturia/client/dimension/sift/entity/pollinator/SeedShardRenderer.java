package com.norako.fracturia.client.dimension.sift.entity.pollinator;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.dimension.sift.entity.pollinator.SeedShard;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

/** Rendu d'un fragment de globe. */
public final class SeedShardRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<SeedShard, R> {
	public SeedShardRenderer(EntityRendererProvider.Context context) {
		super(context, new DefaultedEntityGeoModel<>(Fracturia.id("sift/pollinator/seed_shard")));
	}
}
