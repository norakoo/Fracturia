package com.norako.fracturia.client.dimension.sift.entity.trapper;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.dimension.sift.entity.trapper.TrapperAfterimage;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;

/** Une image rose du Trapper, figée dans son élan et presque transparente. */
public final class TrapperAfterimageRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<TrapperAfterimage, R> {
	private static final Identifier TRAPPER = Fracturia.id("sift/trapper/trapper");

	public TrapperAfterimageRenderer(EntityRendererProvider.Context context) {
		super(context, new DefaultedEntityGeoModel<TrapperAfterimage>(TRAPPER).withAltTexture(Fracturia.id("sift/trapper/trapper_afterimage")));
		withRenderLayer(new ClawLayer<>(this, RenderTypes::entityTranslucentCull));
	}

	@Override
	public int getRenderColor(TrapperAfterimage image, Void unused, float partialTick) {
		return ARGB.white(image.alpha(partialTick));
	}

	@Override
	public RenderType getRenderType(R state, Identifier texture) {
		return RenderTypes.entityTranslucentEmissive(texture);
	}

	@Override
	public void addRenderData(TrapperAfterimage image, Void unused, R state, float partialTick) {
		state.lightCoords = LightCoordsUtil.FULL_BRIGHT;
	}
}
