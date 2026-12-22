package com.norako.fracturia.client.ui.effect.breach;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

/** Ouverture dessinée d'après un {@link BreachStyle} (utilisée par les dimensions célestes). */
public final class StyledBreach extends ShapedBreach {
	private final BreachStyle style;
	/** Hauteur relative (0 à 1) de la pointe qui sort du bord dans chaque colonne. */
	private float[] spike = new float[0];

	public StyledBreach(BreachStyle style) {
		this.style = style;
	}

	@Override
	protected float roughness() {
		return style.roughness;
	}

	@Override
	public void build(int width, int height) {
		super.build(width, height);
		spike = new float[width + 1];
		if (style.spikeChance <= 0.0f) {
			return;
		}
		for (int x = 0; x <= width; x++) {
			if (random.nextFloat() < style.spikeChance) {
				// Une pointe en triangle, plus ou moins large et haute.
				int half = 1 + random.nextInt(3);
				float tall = 0.4f + random.nextFloat() * 0.6f;
				for (int dx = -half; dx <= half; dx++) {
					int i = x + dx;
					if (i >= 0 && i <= width) {
						spike[i] = Math.max(spike[i], tall * (1.0f - Math.abs(dx) / (half + 1.0f)));
					}
				}
			}
		}
	}

	@Override
	protected void column(GuiGraphicsExtractor graphics, int x, int w, int cy, float h, float depth, float alpha, float time) {
		float hw = h;
		if (style.wave > 0.0f && h > 2.0f) {
			hw = Math.max(1.0f, h + style.wave * depth * Mth.sin(time * 2.2f + x * 0.12f));
		}
		int rims = style.rim.length;
		float beat = style.pulse > 0.0f ? 1.0f - style.pulse * 0.5f * (1.0f + Mth.sin(time * 2.6f + x * 0.1f)) : 1.0f;
		glow(graphics, x, w, cy, hw + rims, Math.min(4.0f + hw * 0.35f, style.glowMax), ARGB.color(alpha * style.glowAlpha * beat, style.glow));

		if (spike[x] > 0.0f) {
			float flicker = style.spikeFlicker ? 0.55f + 0.45f * Mth.sin(time * 9.0f + phase[x] * 25.0f) : 1.0f;
			int tall = Math.round(spike[x] * style.spikeMax * Math.max(0.35f, depth) * flicker);
			if (tall > 0) {
				int edge = Math.round(hw + rims);
				int base = ARGB.color(alpha, style.spikeBase);
				int tip = ARGB.color(alpha * 0.85f, style.spikeTip);
				graphics.fillGradient(x, cy - edge - tall, x + w, cy - edge, tip, base);
				if (!style.spikeUpOnly) {
					graphics.fillGradient(x, cy + edge, x + w, cy + edge + tall, base, tip);
				}
			}
		}

		for (int i = 0; i < rims; i++) {
			band(graphics, x, w, cy, hw + (rims - i) - 0.5f, ARGB.color(alpha, style.rim[i]));
		}
		int inner = Math.round(hw - 1.0f);
		if (inner <= 1) {
			return;
		}
		int center = ARGB.color(alpha, ARGB.srgbLerp(0.8f * depth, ARGB.opaque(style.voidColor), ARGB.opaque(style.voidCenter)));
		inside(graphics, x, w, cy, inner, ARGB.color(alpha, style.voidColor), center);
		if (style.particles == BreachStyle.Particles.NONE || phase[x] >= style.particleChance || inner <= 4) {
			return;
		}
		float base = (phase[x] / style.particleChance * 37.0f) % 1.0f;
		float v = (base + time * style.particleSpeed * (0.6f + base)) % 1.0f;
		int py = switch (style.particles) {
			case RISE -> cy + inner - 1 - Math.round(v * (2 * inner - 2));
			case FALL -> cy - inner + 1 + Math.round(v * (2 * inner - 2));
			default -> cy - inner + 1 + Math.round(base * (2 * inner - 2));
		};
		float shine = style.particles == BreachStyle.Particles.TWINKLE
			? Math.max(0.0f, 0.4f + 0.6f * Mth.sin(time * 2.0f + base * 40.0f))
			: Mth.sin(Mth.PI * v);
		int color = style.particleColors[hash(x, 31) % style.particleColors.length];
		graphics.fill(x, py, x + 1, py + 1, ARGB.color(alpha * depth * shine, color));
	}
}
