package com.norako.fracturia.client.dimension.sift.entity.humbler_nymph;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.dimension.sift.entity.humbler_nymph.HumblerNymph;
import com.norako.fracturia.dimension.sift.entity.humbler_nymph.HumblerNymphAction;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.phys.AABB;

/** Rendu du Humbler Nymph. Ses iris glissent dans ses yeux, et ses lames laissent une traînée de lumière. */
public final class HumblerNymphRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<HumblerNymph, R> {
	/** Ses lames tendues débordent de lui, en blocs. */
	private static final double BLADES = 2.5;

	public HumblerNymphRenderer(EntityRendererProvider.Context context) {
		super(context, new DefaultedEntityGeoModel<>(Fracturia.id("sift/humbler_nymph/humbler_nymph")));
		withRenderLayer(new BladeLayer<>(this));
		withRenderLayer(new BladeTrailLayer<>(this));
		shadowRadius = 0.5F;
	}

	@Override
	protected AABB getBoundingBoxForCulling(HumblerNymph nymph, float partialTick) {
		AABB box = super.getBoundingBoxForCulling(nymph, partialTick);
		return nymph.action() == HumblerNymphAction.SPIN ? box.inflate(BLADES, 0.0, BLADES) : box;
	}
}
