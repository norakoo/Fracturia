package com.norako.fracturia.client.ui.effect;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/** Gerbe de particules qui partent d'un point dans toutes les directions (téléportation de l'End...). */
public final class Burst {
	private final float[] angle;
	private final float[] speed;
	private final int[] color;
	private final int[] size;

	public Burst(int count, int[] palette) {
		RandomSource random = RandomSource.create();
		angle = new float[count];
		speed = new float[count];
		color = new int[count];
		size = new int[count];
		for (int i = 0; i < count; i++) {
			angle[i] = random.nextFloat() * Mth.TWO_PI;
			speed[i] = 0.25f + random.nextFloat() * 0.75f;
			color[i] = palette[random.nextInt(palette.length)];
			size[i] = 1 + random.nextInt(3);
		}
	}

	/** @param reach distance parcourue par les particules les plus rapides, en pixels */
	public void extract(GuiGraphicsExtractor graphics, float cx, float cy, float reach, float alpha) {
		for (int i = 0; i < angle.length; i++) {
			float r = reach * speed[i];
			int px = Math.round(cx + Mth.cos(angle[i]) * r);
			int py = Math.round(cy + Mth.sin(angle[i]) * r * 0.7f);
			graphics.fill(px, py, px + size[i], py + size[i], ARGB.color(alpha, color[i]));
		}
	}
}
