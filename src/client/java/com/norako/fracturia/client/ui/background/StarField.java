package com.norako.fracturia.client.ui.background;

import com.norako.fracturia.client.ui.UiRect;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * Ciel étoilé : des étoiles d'un ou deux pixels qui scintillent et dérivent très lentement.
 * Tout est tiré une seule fois au départ ; rien n'est créé pendant le rendu.
 */
public final class StarField {
	private static final int COUNT = 160;
	private static final int[] COLORS = {0xFFFFFF, 0xD9CCFF, 0xB79CFF, 0xFFE3A3};
	/** Dérive horizontale, en fraction de la largeur par seconde. */
	private static final float DRIFT = 0.004f;

	private final float[] x = new float[COUNT];
	private final float[] y = new float[COUNT];
	private final float[] phase = new float[COUNT];
	private final float[] speed = new float[COUNT];
	private final float[] depth = new float[COUNT];
	private final int[] color = new int[COUNT];
	private final boolean[] big = new boolean[COUNT];
	private float time;

	public StarField(long seed) {
		RandomSource random = RandomSource.create(seed);
		for (int i = 0; i < COUNT; i++) {
			x[i] = random.nextFloat();
			y[i] = random.nextFloat();
			phase[i] = random.nextFloat() * Mth.TWO_PI;
			speed[i] = 0.8f + random.nextFloat() * 2.2f;
			depth[i] = 0.3f + random.nextFloat() * 0.7f;
			color[i] = COLORS[random.nextInt(COLORS.length)];
			big[i] = random.nextFloat() < 0.08f;
		}
	}

	public void tick(float dt) {
		time += dt;
	}

	public void extract(GuiGraphicsExtractor graphics, UiRect area, float alpha) {
		for (int i = 0; i < COUNT; i++) {
			float sx = x[i] + time * DRIFT * depth[i];
			sx -= Mth.floor(sx);
			int px = area.x() + Math.round(sx * area.width());
			int py = area.y() + Math.round(y[i] * area.height());
			float twinkle = 0.55f + 0.45f * Mth.sin(time * speed[i] + phase[i]);
			int argb = ARGB.color(alpha * twinkle * depth[i], color[i]);
			int size = big[i] ? 2 : 1;
			graphics.fill(px, py, px + size, py + size, argb);
		}
	}
}
