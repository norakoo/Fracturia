package com.norako.fracturia.client.ui.effect.breach;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * Forme commune des ouvertures des dimensions (la même que la fracture de Fracturia) : un tracé un
 * peu tordu, plus haut au milieu et effilé vers les bords, avec des bords irréguliers. Les
 * sous-classes ne font que dessiner chaque colonne dans leur style. Les formes sont tirées à
 * {@link #build} ; rien n'est créé pendant le rendu.
 */
public abstract class ShapedBreach implements Breach {
	private static final int POINTS = 14;

	protected final RandomSource random = RandomSource.create();
	private final float[] pathOffset = new float[POINTS + 1];
	/** Relief des bords, de -1 à 1, par colonne. */
	protected float[] jagged = new float[0];
	/** Nombre au hasard entre 0 et 1 par colonne (particules, veines...). */
	protected float[] phase = new float[0];
	protected int width;
	protected int height;

	/** Largeur des colonnes : 1 pour une forme lisse, 4 pour une forme en blocs. */
	protected int step() {
		return 1;
	}

	/** Force du relief des bords (0,14 pour la fracture). */
	protected float roughness() {
		return 0.14f;
	}

	@Override
	public void build(int width, int height) {
		this.width = width;
		this.height = height;
		for (int i = 0; i <= POINTS; i++) {
			float t = i / (float) POINTS;
			// Presque droite au milieu, là où sont les textes et les boutons ; plus tordue vers les bords.
			float freedom = Mth.clamp((Math.abs(t - 0.5f) - 0.12f) / 0.38f, 0.0f, 1.0f);
			pathOffset[i] = (random.nextFloat() - 0.5f) * height * 0.22f * freedom;
		}
		jagged = new float[width + 1];
		phase = new float[width + 1];
		float value = 0.0f;
		for (int x = 0; x <= width; x++) {
			if (x % 3 == 0) {
				value = Mth.clamp(value + (random.nextFloat() - 0.5f) * 0.6f, -1.0f, 1.0f);
			}
			jagged[x] = value;
			phase[x] = random.nextFloat();
		}
	}

	@Override
	public float centerY(int x) {
		float t = Mth.clamp(x / (float) width, 0.0f, 1.0f) * POINTS;
		int i = Math.min(POINTS - 1, (int) t);
		float f = t - i;
		f = f * f * (3.0f - 2.0f * f);
		return height / 2.0f + Mth.lerp(f, pathOffset[i], pathOffset[i + 1]);
	}

	@Override
	public final void extract(GuiGraphicsExtractor graphics, float length, float halfOpen, float alpha, float time) {
		if (alpha <= 0.01f || length <= 0.0f) {
			return;
		}
		int step = step();
		int half = width / 2;
		int reach = Math.round(half * length);
		int start = Math.max(0, (half - reach) / step * step);
		for (int x = start; x <= half + reach && x < width; x += step) {
			float t = x / (float) width;
			float envelope = (float) Math.pow(Math.max(0.0f, Mth.sin(Mth.PI * t)), 0.7f);
			float tip = Mth.clamp((reach - Math.abs(x - half)) / 12.0f, 0.15f, 1.0f);
			float open = halfOpen * envelope * (1.0f + roughness() * jagged[x]) * tip;
			float h = Math.max(0.8f * tip, open);
			int cy = Math.round(centerY(x));
			if (step > 1) {
				// Forme en blocs : hauteur et centre alignés sur la grille.
				h = Math.round(h / step) * step;
				cy = Math.round(cy / (float) step) * step;
			}
			float depth = Mth.clamp(open / Math.max(1.0f, halfOpen), 0.0f, 1.0f);
			column(graphics, x, Math.min(step, width - x), cy, h, depth, alpha, time);
		}
	}

	/**
	 * Dessine une colonne de l'ouverture.
	 *
	 * @param w     largeur de la colonne ({@link #step()})
	 * @param h     demi-hauteur de l'ouverture dans cette colonne
	 * @param depth ouverture de la colonne, de 0 (fissure) à 1 (grande ouverte)
	 */
	protected abstract void column(GuiGraphicsExtractor graphics, int x, int w, int cy, float h, float depth, float alpha, float time);

	/** Bande verticale centrée sur {@code cy}, de demi-hauteur {@code halfHeight}. */
	protected static void band(GuiGraphicsExtractor graphics, int x, int w, int cy, float halfHeight, int color) {
		int h = Math.round(halfHeight);
		if (h <= 0) {
			graphics.fill(x, cy, x + w, cy + 1, color);
			return;
		}
		graphics.fill(x, cy - h, x + w, cy + h, color);
	}

	/** Lueur au-dessus et au-dessous de l'ouverture, qui s'efface en s'éloignant. */
	protected static void glow(GuiGraphicsExtractor graphics, int x, int w, int cy, float from, float size, int color) {
		int edge = Math.round(from);
		int end = Math.round(from + size);
		int fade = color & 0x00FFFFFF;
		graphics.fillGradient(x, cy - end, x + w, cy - edge, fade, color);
		graphics.fillGradient(x, cy + edge, x + w, cy + end, color, fade);
	}

	/** Intérieur : plus clair au milieu quand l'ouverture est grande. */
	protected static void inside(GuiGraphicsExtractor graphics, int x, int w, int cy, int inner, int border, int center) {
		graphics.fillGradient(x, cy - inner, x + w, cy, border, center);
		graphics.fillGradient(x, cy, x + w, cy + inner, center, border);
	}

	/** Petit nombre pseudo-aléatoire stable pour une case (a, b). */
	public static int hash(int a, int b) {
		int h = a * 73856093 ^ b * 19349663;
		h ^= h >>> 13;
		h *= 0x5bd1e995;
		h ^= h >>> 15;
		return h & 0x7FFFFFFF;
	}
}
