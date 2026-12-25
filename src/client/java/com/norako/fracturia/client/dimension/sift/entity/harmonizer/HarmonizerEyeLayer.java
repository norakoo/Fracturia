package com.norako.fracturia.client.dimension.sift.entity.harmonizer;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.builtin.TextureLayerGeoLayer;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.dimension.sift.entity.harmonizer.Harmonizer;
import com.norako.fracturia.dimension.sift.entity.harmonizer.HarmonizerAction;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;

/** Son œil s'allume en violet pendant le cri et le vortex. */
final class HarmonizerEyeLayer<R extends EntityRenderState & GeoRenderState> extends TextureLayerGeoLayer<Harmonizer, Void, R> {
	private static final DataTicket<Boolean> LIT = DataTicket.create("fracturia_harmonizer_eye", Boolean.class);
	private static final int LIGHT_UP = 14;

	HarmonizerEyeLayer(HarmonizerRenderer<R> renderer) {
		super(renderer, Fracturia.id("textures/entity/sift/harmonizer/harmonizer_eye.png"), RenderTypes::entityTranslucentEmissive);
	}

	@Override
	public void addRenderData(Harmonizer harmonizer, Void unused, R state, float partialTick) {
		HarmonizerAction action = harmonizer.action();
		boolean attacking = action == HarmonizerAction.SUMMON || action == HarmonizerAction.VORTEX;
		state.addGeckolibData(LIT, attacking && harmonizer.actionTicks() > LIGHT_UP && harmonizer.actionTicks() < action.ticks() - LIGHT_UP);
	}

	@Override
	public void submitRenderTask(RenderPassInfo<R> pass, SubmitNodeCollector collector) {
		if (pass.renderState().getOrDefaultGeckolibData(LIT, false)) {
			super.submitRenderTask(pass, collector);
		}
	}
}
