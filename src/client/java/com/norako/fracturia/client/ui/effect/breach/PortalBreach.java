package com.norako.fracturia.client.ui.effect.breach;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

/**
 * End : un trou s'ouvre sur le ciel du portail de l'End. Le bord est de la pierre de l'End claire,
 * cernée de sombre ; dedans, des points de couleur (sarcelle, vert, bleu, violet) dérivent à des
 * vitesses différentes, comme les couches du portail.
 */
public final class PortalBreach extends ShapedBreach {
	private static final int GLOW = 0x3FD6B8;
	private static final int OUTLINE = 0x1B1A10;
	private static final int END_STONE = 0xDCDFA0;
	private static final int END_STONE_SHADE = 0xA9A86B;
	private static final int VOID = 0x010608;
	private static final int VOID_CENTER = 0x08241F;
	private static final int[] LAYERS = {0x1F7A6C, 0x3FB6A0, 0x9AE6D2, 0x5E3A9E, 0x2D4FA8, 0x7FE0A8};

	@Override
	protected float roughness() {
		return 0.10f;
	}

	@Override
	protected void column(GuiGraphicsExtractor graphics, int x, int w, int cy, float h, float depth, float alpha, float time) {
		glow(graphics, x, w, cy, h + 3.0f, Math.min(4.0f + h * 0.3f, 18.0f), ARGB.color(alpha * 0.25f, GLOW));
		band(graphics, x, w, cy, h + 3.5f, ARGB.color(alpha, OUTLINE));
		band(graphics, x, w, cy, h + 2.5f, ARGB.color(alpha, (hash(x / 2, 4) & 3) == 0 ? END_STONE_SHADE : END_STONE));
		band(graphics, x, w, cy, h + 0.5f, ARGB.color(alpha, OUTLINE));
		int inner = Math.round(h - 1.0f);
		if (inner > 1) {
			int center = ARGB.color(alpha, ARGB.srgbLerp(0.8f * depth, ARGB.opaque(VOID), ARGB.opaque(VOID_CENTER)));
			inside(graphics, x, w, cy, inner, ARGB.color(alpha, VOID), center);
			if (inner > 4) {
				for (int layer = 0; layer < 3; layer++) {
					if (hash(x, layer) % 7 != 0) {
						continue;
					}
					// Chaque couche dérive à sa vitesse, de haut en bas.
					float base = (hash(x, layer + 11) % 1000) / 1000.0f;
					float v = (base + time * (0.03f + 0.04f * layer)) % 1.0f;
					int sy = cy - inner + 1 + Math.round(v * (2 * inner - 2));
					float twinkle = 0.5f + 0.5f * Mth.sin(time * (1.5f + layer) + base * 30.0f);
					int color = LAYERS[(hash(x, layer + 23)) % LAYERS.length];
					graphics.fill(x, sy, x + 1, sy + 1, ARGB.color(alpha * depth * twinkle, color));
				}
			}
		}
	}
}
