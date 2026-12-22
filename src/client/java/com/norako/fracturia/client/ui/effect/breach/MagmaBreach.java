package com.norako.fracturia.client.ui.effect.breach;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

/**
 * Nether : une fissure de magma. Les bords sont de la lave qui rougeoie et palpite ; l'intérieur
 * est une croûte sombre où montent des braises.
 */
public final class MagmaBreach extends ShapedBreach {
	private static final int GLOW = 0xFF4A10;
	private static final int EDGE = 0xB8300A;
	private static final int LAVA = 0xFF8A1E;
	private static final int CORE = 0xFFE08A;
	private static final int CRUST = 0x1A0503;
	private static final int CRUST_CENTER = 0x5A1406;
	private static final int EMBER_HOT = 0xFFD27A;
	private static final int EMBER_COLD = 0xD8380A;

	@Override
	protected float roughness() {
		return 0.24f;
	}

	@Override
	protected void column(GuiGraphicsExtractor graphics, int x, int w, int cy, float h, float depth, float alpha, float time) {
		float pulse = 0.8f + 0.2f * Mth.sin(time * 3.0f + x * 0.15f);
		glow(graphics, x, w, cy, h + 2.0f, Math.min(6.0f + h * 0.45f, 28.0f), ARGB.color(alpha * 0.45f * pulse, GLOW));
		band(graphics, x, w, cy, h + 2.5f, ARGB.color(alpha, EDGE));
		band(graphics, x, w, cy, h + 1.5f, ARGB.color(alpha, ARGB.srgbLerp(pulse, ARGB.opaque(EDGE), ARGB.opaque(LAVA))));
		band(graphics, x, w, cy, h + 0.5f, ARGB.color(alpha, CORE));
		int inner = Math.round(h - 1.0f);
		if (inner > 1) {
			int center = ARGB.color(alpha, ARGB.srgbLerp(0.8f * depth, ARGB.opaque(CRUST), ARGB.opaque(CRUST_CENTER)));
			inside(graphics, x, w, cy, inner, ARGB.color(alpha, CRUST), center);
			if (phase[x] < 0.2f && inner > 4) {
				// Une braise qui monte du bas vers le haut de l'ouverture.
				float v = (phase[x] * 37.0f + time * (0.25f + phase[x] * 2.0f)) % 1.0f;
				int ey = cy + inner - Math.round(v * 2 * inner);
				int color = ARGB.srgbLerp(v, ARGB.opaque(EMBER_HOT), ARGB.opaque(EMBER_COLD));
				graphics.fill(x, ey, x + 1, ey + 1, ARGB.color(alpha * depth * (1.0f - v * 0.7f), color));
			}
		}
	}
}
