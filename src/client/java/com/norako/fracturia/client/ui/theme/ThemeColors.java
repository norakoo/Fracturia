package com.norako.fracturia.client.ui.theme;

import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import net.minecraft.util.Mth;

/**
 * Transforme une couleur de la palette de Fracturia en couleur d'un thème.
 *
 * <p>Seules deux familles de couleurs changent : les violets (teinte 235° à 310°, y compris le
 * lilas pâle du texte) et les dorés (teinte 30° à 55°). Tout le reste (blanc, gris, couleurs de
 * Minecraft) est rendu tel quel. L'opacité n'est jamais touchée. Le script qui génère les sprites
 * des thèmes applique la même formule.
 */
final class ThemeColors {
	private static final float VIOLET_MIN = 235.0f;
	private static final float VIOLET_MAX = 310.0f;
	private static final float VIOLET_CENTER = 255.0f;
	private static final float VIOLET_MIN_SATURATION = 0.10f;
	private static final float GOLD_MIN = 30.0f;
	private static final float GOLD_MAX = 55.0f;
	private static final float GOLD_CENTER = 43.0f;
	private static final float GOLD_MIN_SATURATION = 0.20f;

	private final UiTheme theme;
	/** Couleurs déjà calculées (RVB sans opacité → RVB). */
	private final Int2IntOpenHashMap cache = new Int2IntOpenHashMap();

	ThemeColors(UiTheme theme) {
		this.theme = theme;
		cache.defaultReturnValue(-1);
	}

	int apply(int argb) {
		int rgb = argb & 0xFFFFFF;
		int mapped = cache.get(rgb);
		if (mapped == -1) {
			mapped = transform(rgb);
			if (cache.size() < 4096) {
				cache.put(rgb, mapped);
			}
		}
		return (argb & 0xFF000000) | mapped;
	}

	private int transform(int rgb) {
		float r = ((rgb >> 16) & 0xFF) / 255.0f;
		float g = ((rgb >> 8) & 0xFF) / 255.0f;
		float b = (rgb & 0xFF) / 255.0f;
		float max = Math.max(r, Math.max(g, b));
		float min = Math.min(r, Math.min(g, b));
		float delta = max - min;
		if (max <= 0.0f || delta <= 0.0f) {
			return rgb;
		}
		float s = delta / max;
		float v = max;
		float h;
		if (max == r) {
			h = 60.0f * (((g - b) / delta) % 6.0f);
		} else if (max == g) {
			h = 60.0f * ((b - r) / delta + 2.0f);
		} else {
			h = 60.0f * ((r - g) / delta + 4.0f);
		}
		if (h < 0.0f) {
			h += 360.0f;
		}

		if (h >= VIOLET_MIN && h <= VIOLET_MAX && s >= VIOLET_MIN_SATURATION) {
			return hsv(theme.primaryHue + (h - VIOLET_CENTER), s * theme.primarySaturation, v * theme.primaryValue);
		}
		if (h >= GOLD_MIN && h <= GOLD_MAX && s >= GOLD_MIN_SATURATION) {
			return hsv(theme.accentHue + (h - GOLD_CENTER), s * theme.accentSaturation, v * theme.accentValue);
		}
		return rgb;
	}

	private static int hsv(float hue, float saturation, float value) {
		float h = ((hue % 360.0f) + 360.0f) % 360.0f / 60.0f;
		float s = Mth.clamp(saturation, 0.0f, 1.0f);
		float v = Mth.clamp(value, 0.0f, 1.0f);
		int sector = (int) Math.floor(h) % 6;
		float f = h - (float) Math.floor(h);
		float p = v * (1.0f - s);
		float q = v * (1.0f - f * s);
		float t = v * (1.0f - (1.0f - f) * s);
		float r;
		float g;
		float b;
		switch (sector) {
			case 0 -> { r = v; g = t; b = p; }
			case 1 -> { r = q; g = v; b = p; }
			case 2 -> { r = p; g = v; b = t; }
			case 3 -> { r = p; g = q; b = v; }
			case 4 -> { r = t; g = p; b = v; }
			default -> { r = v; g = p; b = q; }
		}
		return (Math.round(r * 255.0f) << 16) | (Math.round(g * 255.0f) << 8) | Math.round(b * 255.0f);
	}
}
