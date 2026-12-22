package com.norako.fracturia.client.screen.death;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * Étoiles qui filent vers le spectateur, comme quand on fonce dans l'espace : chaque étoile part
 * du fond (profondeur 1) et se rapproche ; plus elle est proche, plus elle s'écarte du centre,
 * plus elle est claire et plus sa traînée est longue. Les tableaux sont créés une fois.
 */
public final class WarpStars {
	private static final int COUNT = 170;
	private static final int[] COLORS = {0xF0E6FF, 0xC9A8FF, 0xFFFFFF, 0xB58CFF};

	private final RandomSource random = RandomSource.create();
	private final float[] angle = new float[COUNT];
	private final float[] depth = new float[COUNT];
	private final float[] speed = new float[COUNT];
	private final int[] color = new int[COUNT];
	private final int[] palette;

	public WarpStars() {
		this(COLORS);
	}

	/** Étoiles des couleurs données (une couleur tirée au hasard par étoile). */
	public WarpStars(int[] palette) {
		this.palette = palette;
		for (int i = 0; i < COUNT; i++) {
			respawn(i);
			depth[i] = 0.1f + random.nextFloat() * 0.9f;
		}
	}

	private void respawn(int i) {
		angle[i] = random.nextFloat() * Mth.TWO_PI;
		depth[i] = 1.0f;
		speed[i] = 0.6f + random.nextFloat() * 0.6f;
		color[i] = palette[random.nextInt(palette.length)];
	}

	/** @param rate vitesse d'ensemble (1 = croisière) */
	public void tick(float dt, float rate) {
		for (int i = 0; i < COUNT; i++) {
			depth[i] -= dt * speed[i] * rate;
			if (depth[i] <= 0.03f) {
				respawn(i);
			}
		}
	}

	public void extract(GuiGraphicsExtractor graphics, int width, int height, float alpha, float trail) {
		float cx = width / 2.0f;
		float cy = height / 2.0f;
		float scale = Math.min(width, height) * 0.06f;
		for (int i = 0; i < COUNT; i++) {
			float near = 1.0f / depth[i] - 1.0f;
			float far = 1.0f / Math.min(1.0f, depth[i] + trail * speed[i]) - 1.0f;
			float r1 = near * scale;
			float r0 = far * scale;
			float dx = Mth.cos(angle[i]);
			float dy = Mth.sin(angle[i]);
			float brightness = Mth.clamp((1.0f - depth[i]) * 1.4f, 0.0f, 1.0f);
			int c = ARGB.color(alpha * brightness, color[i]);
			int steps = Math.max(1, Math.min(80, Math.round(r1 - r0)));
			for (int s = 0; s <= steps; s++) {
				float r = Mth.lerp(s / (float) steps, r0, r1);
				int x = Math.round(cx + dx * r);
				int y = Math.round(cy + dy * r);
				if (x < -1 || y < -1 || x > width || y > height) {
					break;
				}
				graphics.fill(x, y, x + 1, y + 1, c);
			}
		}
	}
}
