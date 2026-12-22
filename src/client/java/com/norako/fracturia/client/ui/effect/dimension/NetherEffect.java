package com.norako.fracturia.client.ui.effect.dimension;

import com.norako.fracturia.client.ui.effect.Drift;
import com.norako.fracturia.client.ui.effect.breach.Breach;
import com.norako.fracturia.client.ui.effect.breach.MagmaBreach;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;

/**
 * Nether : une fissure de magma ({@link MagmaBreach}). Après la plongée, on traverse la lave où
 * montent des braises de plus en plus vite ; la réapparition est une bouffée de flammes, puis de la
 * cendre qui retombe.
 */
final class NetherEffect extends DimensionEffect {
	private static final int[] EMBERS = {0xFFD27A, 0xFF9A2E, 0xFF5A1A, 0xC93A08};
	private static final int[] ASH = {0x5A5552, 0x7A7472, 0x3E3A38, 0x9A9390};
	private final Drift embers = new Drift(170, EMBERS, -0.35f, 2);
	private final Drift ash = new Drift(90, ASH, 0.12f, 2);
	private float lastFlashTime;

	NetherEffect() {
		super("nether");
	}

	@Override
	public Breach newBreach() {
		return new MagmaBreach();
	}

	@Override
	public int tintTop() {
		return 0x1A0402;
	}

	@Override
	public int tintBottom() {
		return 0x3D0B02;
	}

	@Override
	public void tickPassage(float dt, float progress) {
		embers.tick(dt, 1.0f + 3.0f * progress);
	}

	@Override
	public void extractPassage(GuiGraphicsExtractor graphics, int width, int height, float alpha, float progress, float time) {
		graphics.fillGradient(0, 0, width, height, ARGB.color(alpha, 0x140200), ARGB.color(alpha, 0x5A1200));
		embers.extract(graphics, width, height, alpha, time);
	}

	@Override
	public void extractFlash(GuiGraphicsExtractor graphics, int width, int height, float strength, float lineY, float time) {
		ash.tick(Math.max(0.0f, time - lastFlashTime), 1.0f);
		lastFlashTime = time;
		veil(graphics, width, height, strength, lineY, 0xFF6A1A, 0xFFD27A);
		ash.extract(graphics, width, height, Math.min(1.0f, strength * 1.5f), time);
	}
}
