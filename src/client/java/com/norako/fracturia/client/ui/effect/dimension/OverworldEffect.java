package com.norako.fracturia.client.ui.effect.dimension;

import com.norako.fracturia.client.ui.effect.breach.Breach;
import com.norako.fracturia.client.ui.effect.breach.ShapedBreach;
import com.norako.fracturia.client.ui.effect.breach.StoneBreach;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

/**
 * Overworld : la pierre se brise ({@link StoneBreach}). Après la plongée, on est face à un mur de
 * pierre dont les blocs tombent un à un et laissent passer le ciel ; la réapparition est un éclat
 * de lumière du jour.
 */
final class OverworldEffect extends DimensionEffect {
	private static final int CELL = 16;
	private static final int[] STONE = {0x7D7D7D, 0x8F8F8F, 0x6B6B6B, 0x747474, 0x9C9C9C, 0x666666};
	private static final int SKY_TOP = 0x6E9BFF;
	private static final int SKY_BOTTOM = 0xC4DBFF;

	OverworldEffect() {
		super("overworld");
	}

	@Override
	public Breach newBreach() {
		return new StoneBreach();
	}

	@Override
	public int tintTop() {
		return 0x0E0C0A;
	}

	@Override
	public int tintBottom() {
		return 0x22201A;
	}

	@Override
	public void tickPassage(float dt, float progress) {
	}

	@Override
	public void extractPassage(GuiGraphicsExtractor graphics, int width, int height, float alpha, float progress, float time) {
		graphics.fillGradient(0, 0, width, height, ARGB.color(alpha, SKY_TOP), ARGB.color(alpha, SKY_BOTTOM));
		// Le mur de pierre : chaque bloc tombe à son tour, de plus en plus vite.
		int cols = width / CELL + 1;
		int rows = height / CELL + 1;
		for (int cx = 0; cx < cols; cx++) {
			for (int cy = 0; cy < rows; cy++) {
				int hash = ShapedBreach.hash(cx, cy);
				float delay = (hash % 1000) / 1000.0f * 0.55f + 0.1f * (1.0f - cy / (float) rows);
				float fall = Mth.clamp((progress - delay) / 0.35f, 0.0f, 1.0f);
				int y = cy * CELL + Math.round(fall * fall * height * 1.3f);
				if (y >= height) {
					continue;
				}
				int x = cx * CELL;
				int color = STONE[hash % STONE.length];
				graphics.fill(x, y, x + CELL, y + CELL, ARGB.color(alpha, color));
				graphics.fill(x, y + CELL - 1, x + CELL, y + CELL, ARGB.color(alpha, 0x4A4A4A));
				graphics.fill(x + CELL - 1, y, x + CELL, y + CELL - 1, ARGB.color(alpha, 0x5A5A5A));
			}
		}
	}

	@Override
	public void extractFlash(GuiGraphicsExtractor graphics, int width, int height, float strength, float lineY, float time) {
		veil(graphics, width, height, strength, lineY, 0xFFF1C9, 0xFFFFFF);
		// Rayons de soleil depuis le haut de l'écran.
		for (int i = 0; i < 6; i++) {
			int x = Math.round(width * (0.1f + i * 0.16f) + Mth.sin(time * 0.8f + i) * 8.0f);
			graphics.fillGradient(x, 0, x + 10 + i % 3 * 6, height, ARGB.color(0.35f * strength, 0xFFFFFF), ARGB.color(0.0f, 0xFFFFFF));
		}
	}
}
