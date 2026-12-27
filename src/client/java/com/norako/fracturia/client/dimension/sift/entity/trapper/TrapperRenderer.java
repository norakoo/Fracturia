package com.norako.fracturia.client.dimension.sift.entity.trapper;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.dimension.sift.entity.trapper.Trapper;
import com.norako.fracturia.dimension.sift.entity.trapper.TrapperAction;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.AABB;

/** Rendu du Trapper. Ses iris glissent dans ses yeux, et ses griffes laissent une traînée rose. */
public final class TrapperRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<Trapper, R> {
	/** L'onde de son invocation déborde de lui, en blocs. */
	private static final double WAVE = 3.6;

	public TrapperRenderer(EntityRendererProvider.Context context) {
		super(context, new DefaultedEntityGeoModel<>(Fracturia.id("sift/trapper/trapper")));
		withRenderLayer(new ClawLayer<>(this, RenderTypes::entityCutoutCull));
		withRenderLayer(new TrapperLightLayer<>(this));
		shadowRadius = 0.45F;
	}

	@Override
	protected AABB getBoundingBoxForCulling(Trapper trapper, float partialTick) {
		AABB box = super.getBoundingBoxForCulling(trapper, partialTick);
		return trapper.action() == TrapperAction.NONE ? box : box.inflate(WAVE, 0.5, WAVE);
	}
}
