package com.norako.fracturia.client.ui.effect;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * Particules qui dérivent sur tout l'écran (braises qui montent, cendre qui tombe, poussière de
 * sculk...), avec un léger balancement. Quand une particule sort de l'écran, elle revient de
 * l'autre côté. Les positions sont en part de l'écran ; les tableaux sont créés une fois.
 */
public final class Drift {
	private final RandomSource random = RandomSource.create();
	private final float[] x;
	private final float[] y;
	private final float[] speed;
	private final float[] sway;
	private final int[] color;
	private final int[] size;
	/** Vitesse verticale, en hauteurs d'écran par seconde (négative = vers le haut). */
	private final float velocity;

	public Drift(int count, int[] palette, float velocity, int maxSize) {
		this.velocity = velocity;
		x = new float[count];
		y = new float[count];
		speed = new float[count];
		sway = new float[count];
		color = new int[count];
		size = new int[count];
		for (int i = 0; i < count; i++) {
			x[i] = random.nextFloat();
			y[i] = random.nextFloat();
			speed[i] = 0.5f + random.nextFloat();
			sway[i] = random.nextFloat() * Mth.TWO_PI;
			color[i] = palette[random.nextInt(palette.length)];
			size[i] = 1 + random.nextInt(Math.max(1, maxSize));
		}
	}

	public void tick(float dt, float rate) {
		for (int i = 0; i < x.length; i++) {
			y[i] += velocity * speed[i] * dt * rate;
			if (y[i] < -0.02f) {
				y[i] += 1.04f;
				x[i] = random.nextFloat();
			} else if (y[i] > 1.02f) {
				y[i] -= 1.04f;
				x[i] = random.nextFloat();
			}
		}
	}

	public void extract(GuiGraphicsExtractor graphics, int width, int height, float alpha, float time) {
		for (int i = 0; i < x.length; i++) {
			int px = Math.round(x[i] * width + Mth.sin(time * 1.4f + sway[i]) * 3.0f);
			int py = Math.round(y[i] * height);
			float flicker = 0.65f + 0.35f * Mth.sin(time * 5.0f + sway[i] * 3.0f);
			graphics.fill(px, py, px + size[i], py + size[i], ARGB.color(alpha * flicker, color[i]));
		}
	}
}
