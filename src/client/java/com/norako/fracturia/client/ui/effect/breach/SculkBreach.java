package com.norako.fracturia.client.ui.effect.breach;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

/**
 * The Sift : le sculk. Les bords sont une masse de sculk sombre parcourue de veines turquoise qui
 * pulsent ; dedans, l'obscurité, où flottent quelques lueurs d'âmes.
 */
public final class SculkBreach extends ShapedBreach {
	private static final int GLOW = 0x19C3CF;
	private static final int SCULK = 0x06222C;
	private static final int SCULK_LIGHT = 0x0D3C4A;
	private static final int VEIN = 0x2EE6EA;
	private static final int DARK = 0x00070A;
	private static final int DARK_CENTER = 0x032B33;
	private static final int SOUL = 0x8CF7F2;

	@Override
	protected float roughness() {
		return 0.22f;
	}

	@Override
	protected void column(GuiGraphicsExtractor graphics, int x, int w, int cy, float h, float depth, float alpha, float time) {
		float pulse = 0.5f + 0.5f * Mth.sin(time * 2.4f - x * 0.08f);
		glow(graphics, x, w, cy, h + 3.5f, Math.min(4.0f + h * 0.3f, 16.0f), ARGB.color(alpha * 0.28f * (0.6f + 0.4f * pulse), GLOW));
		band(graphics, x, w, cy, h + 3.5f, ARGB.color(alpha, (hash(x / 2, 8) & 1) == 0 ? SCULK : SCULK_LIGHT));
		int hh = Math.round(h);
		if (jagged[x] > 0.3f) {
			// Une veine qui pulse sur le bord du sculk.
			int vein = ARGB.color(alpha * (0.35f + 0.65f * pulse), VEIN);
			graphics.fill(x, cy - hh - 3, x + w, cy - hh - 1, vein);
			graphics.fill(x, cy + hh + 1, x + w, cy + hh + 3, vein);
		} else {
			band(graphics, x, w, cy, h + 0.5f, ARGB.color(alpha * 0.8f, 0x0E5A66));
		}
		int inner = Math.round(h - 1.0f);
		if (inner > 1) {
			int center = ARGB.color(alpha, ARGB.srgbLerp(0.8f * depth, ARGB.opaque(DARK), ARGB.opaque(DARK_CENTER)));
			inside(graphics, x, w, cy, inner, ARGB.color(alpha, DARK), center);
			if (phase[x] < 0.08f && inner > 4) {
				float v = (phase[x] * 61.0f + time * 0.12f) % 1.0f;
				int sy = cy + inner - 1 - Math.round(v * (2 * inner - 2));
				float glowAlpha = (0.4f + 0.6f * Mth.sin(time * 1.8f + phase[x] * 80.0f)) * Mth.sin(Mth.PI * v);
				graphics.fill(x, sy, x + 1, sy + 1, ARGB.color(alpha * depth * Math.max(0.0f, glowAlpha), SOUL));
			}
		}
	}
}
