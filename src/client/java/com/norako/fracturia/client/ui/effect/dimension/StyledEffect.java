package com.norako.fracturia.client.ui.effect.dimension;

import com.norako.fracturia.client.screen.death.WarpStars;
import com.norako.fracturia.client.ui.effect.Burst;
import com.norako.fracturia.client.ui.effect.Drift;
import com.norako.fracturia.client.ui.effect.breach.Breach;
import com.norako.fracturia.client.ui.effect.breach.BreachStyle;
import com.norako.fracturia.client.ui.effect.breach.StyledBreach;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import org.jspecify.annotations.Nullable;

/** Effet de dimension décrit par des réglages ({@link BreachStyle}, {@link EffectStyle}). */
final class StyledEffect extends DimensionEffect {
	private final BreachStyle breach;
	private final EffectStyle style;
	private final @Nullable Drift drift;
	private final @Nullable WarpStars stars;
	private final @Nullable Burst burst;
	private final @Nullable Drift fall;
	private float lastFlashTime;

	StyledEffect(String key, BreachStyle breach, EffectStyle style) {
		super(key);
		this.breach = breach;
		this.style = style;
		drift = style.driftColors != null ? new Drift(style.driftCount, style.driftColors, style.driftVelocity, style.driftSize) : null;
		stars = style.stars != null ? new WarpStars(style.stars) : null;
		burst = style.burstColors != null ? new Burst(150, style.burstColors) : null;
		fall = style.fallColors != null ? new Drift(100, style.fallColors, style.fallVelocity, 2) : null;
	}

	@Override
	public Breach newBreach() {
		return new StyledBreach(breach);
	}

	@Override
	public int tintTop() {
		return style.tintTop;
	}

	@Override
	public int tintBottom() {
		return style.tintBottom;
	}

	@Override
	public void tickPassage(float dt, float progress) {
		if (drift != null) {
			drift.tick(dt, 1.0f + 2.0f * progress);
		}
		if (stars != null) {
			stars.tick(dt, style.starsRate * (1.0f + 2.0f * progress));
		}
	}

	@Override
	public void extractPassage(GuiGraphicsExtractor graphics, int width, int height, float alpha, float progress, float time) {
		graphics.fillGradient(0, 0, width, height, ARGB.color(alpha, style.passageTop), ARGB.color(alpha, style.passageBottom));
		if (stars != null) {
			stars.extract(graphics, width, height, alpha, 0.02f + 0.06f * progress);
		}
		if (drift != null) {
			drift.extract(graphics, width, height, alpha, time);
		}
		if (style.ringColor != -1) {
			float maxRadius = Math.max(width, height) * 0.75f;
			for (int i = 0; i < 4; i++) {
				float wave = (time * 0.6f + i / 4.0f) % 1.0f;
				ring(graphics, width / 2, height / 2, Math.round(wave * maxRadius), alpha * (1.0f - wave) * 0.8f, style.ringColor);
			}
		}
	}

	@Override
	public void extractFlash(GuiGraphicsExtractor graphics, int width, int height, float strength, float lineY, float time) {
		veil(graphics, width, height, strength * style.flashStrength, lineY, style.flashColor, style.flashCore);
		if (burst != null) {
			burst.extract(graphics, width / 2.0f, height * lineY, Math.min(width, height) * (0.1f + time * 0.9f), strength);
		}
		if (fall != null) {
			fall.tick(Math.max(0.0f, time - lastFlashTime), 1.0f);
			lastFlashTime = time;
			fall.extract(graphics, width, height, Math.min(1.0f, strength * 1.5f), time);
		}
	}

	/** Onde ovale faite de petits carrés. */
	private static void ring(GuiGraphicsExtractor graphics, int cx, int cy, int radius, float alpha, int color) {
		if (alpha <= 0.01f || radius <= 2) {
			return;
		}
		int c = ARGB.color(alpha, color);
		int steps = Math.min(160, Math.max(24, radius / 2));
		for (int i = 0; i < steps; i++) {
			float a = i / (float) steps * (float) (Math.PI * 2.0);
			int x = Math.round(cx + (float) Math.cos(a) * radius);
			int y = Math.round(cy + (float) Math.sin(a) * radius * 0.6f);
			graphics.fill(x, y, x + 2, y + 2, c);
		}
	}
}
