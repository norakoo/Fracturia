package com.norako.fracturia.client.ui.effect.dimension;

import com.norako.fracturia.client.screen.death.WarpStars;
import com.norako.fracturia.client.ui.effect.Burst;
import com.norako.fracturia.client.ui.effect.breach.Breach;
import com.norako.fracturia.client.ui.effect.breach.PortalBreach;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;

/**
 * End : un trou sur le ciel du portail de l'End ({@link PortalBreach}). Après la plongée, on
 * traverse le ciel du portail ; la réapparition est une téléportation, avec la gerbe de particules
 * violettes de l'Enderman.
 */
final class EndEffect extends DimensionEffect {
	private static final int[] PORTAL = {0x1F7A6C, 0x3FB6A0, 0x9AE6D2, 0x5E3A9E, 0x2D4FA8, 0x7FE0A8};
	private static final int[] TELEPORT = {0xE36BFF, 0xB43CFF, 0x7A2BD9, 0xF2B6FF, 0xCC55FF};
	private final WarpStars stars = new WarpStars(PORTAL);
	private final Burst burst = new Burst(160, TELEPORT);

	EndEffect() {
		super("end");
	}

	@Override
	public Breach newBreach() {
		return new PortalBreach();
	}

	@Override
	public int tintTop() {
		return 0x020807;
	}

	@Override
	public int tintBottom() {
		return 0x071816;
	}

	@Override
	public void tickPassage(float dt, float progress) {
		stars.tick(dt, 0.6f + 1.5f * progress);
	}

	@Override
	public void extractPassage(GuiGraphicsExtractor graphics, int width, int height, float alpha, float progress, float time) {
		graphics.fillGradient(0, 0, width, height, ARGB.color(alpha, 0x010506), ARGB.color(alpha, 0x06201E));
		stars.extract(graphics, width, height, alpha, 0.01f + 0.04f * progress);
	}

	@Override
	public void extractFlash(GuiGraphicsExtractor graphics, int width, int height, float strength, float lineY, float time) {
		veil(graphics, width, height, strength * 0.8f, lineY, 0x9B4DFF, 0xF2B6FF);
		burst.extract(graphics, width / 2.0f, height * lineY, Math.min(width, height) * (0.1f + time * 0.9f), strength);
	}
}
