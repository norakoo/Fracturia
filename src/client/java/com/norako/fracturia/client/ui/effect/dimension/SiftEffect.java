package com.norako.fracturia.client.ui.effect.dimension;

import com.norako.fracturia.client.ui.effect.Drift;
import com.norako.fracturia.client.ui.effect.breach.Breach;
import com.norako.fracturia.client.ui.effect.breach.SculkBreach;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;

/**
 * The Sift : le sculk ({@link SculkBreach}). Après la plongée, on est dans l'obscurité où passent
 * les ondes carrées d'un hurleur de sculk ; la réapparition est une onde turquoise qui balaie
 * l'écran.
 */
final class SiftEffect extends DimensionEffect {
	private static final int WAVE = 0x2EE6EA;
	private static final int[] SOULS = {0x8CF7F2, 0x2EE6EA, 0x19A3AD};
	private final Drift souls = new Drift(80, SOULS, -0.06f, 2);

	SiftEffect() {
		super("sift");
	}

	@Override
	public Breach newBreach() {
		return new SculkBreach();
	}

	@Override
	public int tintTop() {
		return 0x00090C;
	}

	@Override
	public int tintBottom() {
		return 0x032229;
	}

	@Override
	public void tickPassage(float dt, float progress) {
		souls.tick(dt, 1.0f + progress);
	}

	@Override
	public void extractPassage(GuiGraphicsExtractor graphics, int width, int height, float alpha, float progress, float time) {
		graphics.fillGradient(0, 0, width, height, ARGB.color(alpha, 0x000608), ARGB.color(alpha, 0x022A33));
		souls.extract(graphics, width, height, alpha, time);
		float maxRadius = Math.max(width, height) * 0.75f;
		for (int i = 0; i < 5; i++) {
			float wave = (time * 0.7f + i / 5.0f) % 1.0f;
			ring(graphics, width / 2, height / 2, Math.round(wave * maxRadius), alpha * (1.0f - wave));
		}
	}

	@Override
	public void extractFlash(GuiGraphicsExtractor graphics, int width, int height, float strength, float lineY, float time) {
		veil(graphics, width, height, strength * 0.85f, lineY, 0x14A7B2, 0x8CF7F2);
		float maxRadius = Math.max(width, height);
		for (int i = 0; i < 3; i++) {
			float wave = Math.min(1.0f, time * 0.9f + i * 0.15f);
			ring(graphics, width / 2, Math.round(height * lineY), Math.round(wave * maxRadius), strength * (1.0f - wave));
		}
	}

	/** Onde carrée, comme les particules du hurleur de sculk. */
	private static void ring(GuiGraphicsExtractor graphics, int cx, int cy, int radius, float alpha) {
		if (alpha <= 0.01f || radius <= 0) {
			return;
		}
		int color = ARGB.color(alpha, WAVE);
		int ry = Math.round(radius * 0.7f);
		graphics.fill(cx - radius, cy - ry, cx + radius, cy - ry + 2, color);
		graphics.fill(cx - radius, cy + ry - 2, cx + radius, cy + ry, color);
		graphics.fill(cx - radius, cy - ry + 2, cx - radius + 2, cy + ry - 2, color);
		graphics.fill(cx + radius - 2, cy - ry + 2, cx + radius, cy + ry - 2, color);
	}
}
