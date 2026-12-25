package com.norako.fracturia.client.dimension.sift.entity.pollinator;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.dimension.sift.entity.pollinator.SeedGlobe;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.jspecify.annotations.Nullable;

/** Rendu du globe de graines, qui blanchit par à-coups avant d'éclater. */
public final class SeedGlobeRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<SeedGlobe, R> {
	public SeedGlobeRenderer(EntityRendererProvider.Context context) {
		super(context, new DefaultedEntityGeoModel<>(Fracturia.id("sift/pollinator/seed_globe")));
		shadowRadius = 0.3F;
	}

	@Override
	public int getPackedOverlay(SeedGlobe globe, @Nullable Void relatedObject, float whiteness, float partialTick) {
		return OverlayTexture.pack(globe.flash(partialTick), false);
	}
}
