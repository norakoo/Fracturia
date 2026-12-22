package com.norako.fracturia.client.screen.death;

import com.norako.fracturia.client.ui.effect.breach.Breach;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * La faille de l'écran de mort : une fissure part du centre de l'écran et file vers les bords,
 * puis s'ouvre en une large faille horizontale qui reste ouverte (le contenu de l'écran est dessiné
 * dedans). Elle peut ensuite se refermer jusqu'à n'être plus qu'un trait.
 *
 * <p>Dessinée colonne par colonne : chaque colonne a un centre (le tracé un peu tordu de la faille)
 * et une demi-hauteur (plus grande au milieu, avec des bords déchiquetés). Les formes sont tirées
 * à l'ouverture et quand l'écran change de taille ; rien n'est créé pendant le rendu.
 */
public final class DeathRift implements Breach {
	private static final int POINTS = 14;
	private static final int CORE_COLOR = 0xF0DCFF;
	private static final int EDGE_COLOR = 0x8B4DFF;
	private static final int GLOW_COLOR = 0xB07CFF;
	private static final int VOID_COLOR = 0x07030F;
	private static final int VOID_CENTER_COLOR = 0x1A0B33;

	private final RandomSource random = RandomSource.create();
	private final float[] pathOffset = new float[POINTS + 1];
	private float[] jagged = new float[0];
	/** Étoiles du vide : position verticale dans la faille (-1 à 1) par colonne, NaN s'il n'y en a pas. */
	private float[] starY = new float[0];
	private float[] starPhase = new float[0];
	private int width;
	private int height;

	/** Tire une nouvelle forme pour un écran de cette taille. */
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
		float value = 0.0f;
		for (int x = 0; x <= width; x++) {
			// Bords déchiquetés : un relief qui change par petits paliers.
			if (x % 3 == 0) {
				value = Mth.clamp(value + (random.nextFloat() - 0.5f) * 0.6f, -1.0f, 1.0f);
			}
			jagged[x] = value;
		}
		starY = new float[width + 1];
		starPhase = new float[width + 1];
		for (int x = 0; x <= width; x++) {
			starY[x] = random.nextInt(7) == 0 ? (random.nextFloat() * 2.0f - 1.0f) * 0.8f : Float.NaN;
			starPhase[x] = random.nextFloat() * Mth.TWO_PI;
		}
	}

	/** Centre vertical de la faille dans la colonne {@code x}. */
	@Override
	public float centerY(int x) {
		float t = Mth.clamp(x / (float) width, 0.0f, 1.0f) * POINTS;
		int i = Math.min(POINTS - 1, (int) t);
		float f = t - i;
		f = f * f * (3.0f - 2.0f * f);
		return height / 2.0f + Mth.lerp(f, pathOffset[i], pathOffset[i + 1]);
	}

	/**
	 * @param length    part de la largeur de l'écran déjà fissurée, depuis le centre (0 à 1)
	 * @param halfOpen  demi-hauteur de la faille ouverte au milieu de l'écran, en pixels (0 = simple fissure)
	 * @param alpha     opacité de l'ensemble
	 * @param time      temps en secondes, pour le scintillement des étoiles
	 */
	@Override
	public void extract(GuiGraphicsExtractor graphics, float length, float halfOpen, float alpha, float time) {
		if (alpha <= 0.01f || length <= 0.0f) {
			return;
		}
		int half = width / 2;
		int reach = Math.round(half * length);
		int glowColor = ARGB.color(alpha * 0.35f, GLOW_COLOR);
		int glowFade = ARGB.color(0.0f, GLOW_COLOR);
		int edgeColor = ARGB.color(alpha, EDGE_COLOR);
		int coreColor = ARGB.color(alpha, CORE_COLOR);
		for (int x = half - reach; x <= half + reach && x < width; x++) {
			if (x < 0) {
				continue;
			}
			float t = x / (float) width;
			// Plus haute au milieu de l'écran, effilée vers les bords.
			float envelope = (float) Math.pow(Math.max(0.0f, Mth.sin(Mth.PI * t)), 0.7f);
			// La fissure s'affine aussi vers sa pointe pendant qu'elle se propage.
			float tip = Mth.clamp((reach - Math.abs(x - half)) / 12.0f, 0.15f, 1.0f);
			float open = halfOpen * envelope * (1.0f + 0.14f * jagged[x]) * tip;
			float thin = 0.8f * tip;
			float h = Math.max(thin, open);
			int cy = Math.round(centerY(x));
			float glow = Math.min(4.0f + h * 0.35f, 22.0f);
			// Lueur qui s'efface en s'éloignant des bords de la faille.
			int edge = Math.round(h + 1.5f);
			int glowEnd = Math.round(h + 1.5f + glow);
			graphics.fillGradient(x, cy - glowEnd, x + 1, cy - edge, glowFade, glowColor);
			graphics.fillGradient(x, cy + edge, x + 1, cy + glowEnd, glowColor, glowFade);
			fillColumn(graphics, x, cy, h + 1.5f, edgeColor);
			fillColumn(graphics, x, cy, h + 0.5f, coreColor);
			int inner = Math.round(h - 1.0f);
			if (inner > 1) {
				// L'intérieur : le vide, un peu plus clair en son milieu, avec quelques étoiles.
				float depth = Mth.clamp(open / Math.max(1.0f, halfOpen), 0.0f, 1.0f);
				int center = ARGB.color(alpha, ARGB.srgbLerp(0.8f * depth, ARGB.opaque(VOID_COLOR), ARGB.opaque(VOID_CENTER_COLOR)));
				int border = ARGB.color(alpha, VOID_COLOR);
				graphics.fillGradient(x, cy - inner, x + 1, cy, border, center);
				graphics.fillGradient(x, cy, x + 1, cy + inner, center, border);
				if (!Float.isNaN(starY[x]) && inner > 4) {
					float twinkle = 0.45f + 0.55f * Mth.sin(time * 2.2f + starPhase[x]);
					int sy = cy + Math.round(starY[x] * (inner - 2));
					graphics.fill(x, sy, x + 1, sy + 1, ARGB.color(alpha * depth * Math.max(0.0f, twinkle), CORE_COLOR));
				}
			}
		}
	}

	private static void fillColumn(GuiGraphicsExtractor graphics, int x, int cy, float halfHeight, int color) {
		int h = Math.round(halfHeight);
		if (h <= 0) {
			graphics.fill(x, cy, x + 1, cy + 1, color);
			return;
		}
		graphics.fill(x, cy - h, x + 1, cy + h, color);
	}
}
