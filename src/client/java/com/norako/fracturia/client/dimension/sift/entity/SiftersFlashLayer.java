package com.norako.fracturia.client.dimension.sift.entity;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.constant.DataTickets;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.builtin.TextureLayerGeoLayer;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.dimension.sift.entity.SiftersBoost;
import com.norako.fracturia.registry.FracturiaAttachments;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/**
 * Fait clignoter un Sifter : en jaune quand un lien de vie l'aide, en violet quand il est enragé.
 * Ceux qu'un Harmonizer invoque arrivent tout violets, puis retrouvent leurs couleurs.
 * Sa silhouette blanche (la texture « _flash ») est colorée puis posée par-dessus lui.
 */
public class SiftersFlashLayer<T extends Entity & GeoAnimatable, R extends GeoRenderState> extends TextureLayerGeoLayer<T, Void, R> {
	private static final DataTicket<Integer> FLASH = DataTicket.create("fracturia_sifters_flash", Integer.class);

	protected static final int NONE = 0;
	private static final int LINKED = 0xFFD640;
	private static final int ENRAGED = 0xB040FF;
	/** Durée d'un clignotement, en ticks, et opacité la plus faible et la plus forte. */
	private static final float PERIOD = 8.0F;
	private static final float MIN_ALPHA = 0.14F;
	private static final float MAX_ALPHA = 0.6F;
	/** Un Sifter invoqué reste violet ce temps-là, en ticks. */
	private static final float ARRIVAL = 24.0F;
	private static final float ARRIVAL_ALPHA = 0.9F;

	/** @param name nom du Sifter, qui est aussi celui de son dossier de textures */
	public SiftersFlashLayer(GeoRenderer<T, Void, R> renderer, String name) {
		super(renderer, Fracturia.id("textures/entity/sift/" + name + "/" + name + "_flash.png"), RenderTypes::entityTranslucentEmissive);
	}

	/** Couleur et opacité du moment, ou NONE. */
	protected int flash(T sifter, float partialTick) {
		float arrival = arrival(sifter, partialTick);
		if (arrival < 1.0F) {
			return ARGB.color(ARRIVAL_ALPHA * (1.0F - arrival), ENRAGED);
		}
		if (SiftersBoost.isLinked(sifter)) {
			return pulse(LINKED, sifter.tickCount + partialTick);
		}
		return SiftersBoost.isEnraged(sifter) ? pulse(ENRAGED, sifter.tickCount + partialTick) : NONE;
	}

	/** De 0, l'instant où il sort du sol, à 1. */
	private static float arrival(Entity sifter, float partialTick) {
		Long since = sifter.getAttached(FracturiaAttachments.SUMMONED_AT);
		return since == null ? 1.0F : Mth.clamp((sifter.level().getGameTime() - since + partialTick) / ARRIVAL, 0.0F, 1.0F);
	}

	private static int pulse(int color, float time) {
		float wave = 0.5F - 0.5F * Mth.cos(time / PERIOD * Mth.TWO_PI);
		return ARGB.color(Mth.lerp(wave, MIN_ALPHA, MAX_ALPHA), color);
	}

	@Override
	public void addRenderData(T sifter, Void unused, R state, float partialTick) {
		state.addGeckolibData(FLASH, flash(sifter, partialTick));
	}

	/** Le modèle est redessiné avec la couleur du clignotement et en pleine lumière, puis tout est remis comme avant. */
	@Override
	public void submitRenderTask(RenderPassInfo<R> pass, SubmitNodeCollector collector) {
		R state = pass.renderState();
		int flash = state.getOrDefaultGeckolibData(FLASH, NONE);
		if (flash == NONE) {
			return;
		}
		int color = pass.renderColor();
		int light = pass.packedLight();
		int overlay = pass.packedOverlay();
		dress(state, flash, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
		super.submitRenderTask(pass, collector);
		dress(state, color, light, overlay);
	}

	private static void dress(GeoRenderState state, int color, int light, int overlay) {
		state.addGeckolibData(DataTickets.RENDER_COLOR, color);
		state.addGeckolibData(DataTickets.PACKED_LIGHT, light);
		state.addGeckolibData(DataTickets.PACKED_OVERLAY, overlay);
	}
}
