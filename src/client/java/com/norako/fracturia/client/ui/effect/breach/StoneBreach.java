package com.norako.fracturia.client.ui.effect.breach;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

/**
 * Overworld : la pierre se brise. La fissure est une ligne sombre en escalier, comme un bloc qu'on
 * mine ; l'ouverture est un trou dans la roche, bordé de blocs de pierre (avec un peu de mousse),
 * et dans l'obscurité de la grotte brillent quelques minerais.
 */
public final class StoneBreach extends ShapedBreach {
	private static final int CELL = 4;
	private static final int[] STONE = {0x7D7D7D, 0x8F8F8F, 0x6B6B6B, 0x747474, 0x9C9C9C, 0x666666};
	private static final int MOSS = 0x5D8A3A;
	private static final int CRACK = 0x1C1C1C;
	private static final int CRACK_LIGHT = 0xA8A8A8;
	private static final int OUTLINE = 0x262422;
	private static final int CAVE = 0x0E0C0A;
	private static final int CAVE_CENTER = 0x2A251F;
	private static final int[] ORES = {0xD8AF93, 0xFCEE4B, 0x5DECF5, 0x17DD62, 0xFF4F4F};

	@Override
	protected int step() {
		return CELL;
	}

	@Override
	protected float roughness() {
		return 0.18f;
	}

	@Override
	protected void column(GuiGraphicsExtractor graphics, int x, int w, int cy, float h, float depth, float alpha, float time) {
		int hh = Math.round(h);
		if (hh < CELL) {
			// Simple fissure : une ligne sombre en escalier, éclairée par-dessus.
			int jog = (hash(x / CELL, 3) % 3 - 1);
			graphics.fill(x, cy - 1 + jog, x + w, cy + 1 + jog, ARGB.color(alpha, CRACK));
			graphics.fill(x, cy - 2 + jog, x + w, cy - 1 + jog, ARGB.color(alpha * 0.7f, CRACK_LIGHT));
			return;
		}
		// Ombre portée autour du trou.
		glow(graphics, x, w, cy, hh + CELL * 2, 8.0f, ARGB.color(alpha * 0.45f, 0x000000));
		// Deux rangées de blocs de pierre au-dessus et au-dessous.
		int cellX = x / CELL;
		for (int k = 0; k < 2; k++) {
			int top = cy - hh - CELL * (k + 1);
			int bottom = cy + hh + CELL * k;
			int topColor = STONE[hash(cellX, top / CELL + 1000) % STONE.length];
			if (k == 1 && hash(cellX, 77) % 7 == 0) {
				topColor = MOSS;
			}
			graphics.fill(x, top, x + w, top + CELL, ARGB.color(alpha, topColor));
			graphics.fill(x, bottom, x + w, bottom + CELL, ARGB.color(alpha, STONE[hash(cellX, bottom / CELL + 2000) % STONE.length]));
		}
		graphics.fill(x, cy - hh - 1, x + w, cy - hh, ARGB.color(alpha, OUTLINE));
		graphics.fill(x, cy + hh, x + w, cy + hh + 1, ARGB.color(alpha, OUTLINE));
		int inner = hh - 1;
		if (inner > 1) {
			int center = ARGB.color(alpha, ARGB.srgbLerp(0.8f * depth, ARGB.opaque(CAVE), ARGB.opaque(CAVE_CENTER)));
			inside(graphics, x, w, cy, inner, ARGB.color(alpha, CAVE), center);
			// Un minerai de temps en temps, qui accroche la lumière.
			if (phase[x] < 0.16f && inner > 8) {
				int oy = cy + (hash(cellX, 9) % (2 * inner - 8)) - (inner - 4);
				float shine = 0.55f + 0.45f * Mth.sin(time * 1.6f + phase[x] * 40.0f);
				int ore = ORES[hash(cellX, 5) % ORES.length];
				graphics.fill(x + 1, oy, x + 3, oy + 2, ARGB.color(alpha * depth * shine, ore));
			}
		}
	}
}
