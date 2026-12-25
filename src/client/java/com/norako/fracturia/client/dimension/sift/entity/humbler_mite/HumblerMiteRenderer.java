package com.norako.fracturia.client.dimension.sift.entity.humbler_mite;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.dimension.sift.entity.humbler_mite.HumblerMite;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Rendu du Humbler Mite, qui clignote en blanc avant d'exploser. Ses iris glissent dans ses yeux. */
public final class HumblerMiteRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<HumblerMite, R> {
	public HumblerMiteRenderer(EntityRendererProvider.Context context) {
		super(context, new DefaultedEntityGeoModel<>(Fracturia.id("sift/humbler_mite/humbler_mite")));
		shadowRadius = 0.5F;
	}

	/** Sa mort a sa propre animation : il ne bascule pas une deuxième fois. */
	@Override
	protected float getDeathMaxRotation(GeoRenderState state) {
		return 0.0F;
	}

	/** Mort, il ne rougit qu'un instant, puis il blanchit. */
	@Override
	public int getPackedOverlay(HumblerMite mite, Void unused, float whiteness, float partialTick) {
		return OverlayTexture.pack(mite.flash(partialTick), mite.hurtTime > 0);
	}
}
