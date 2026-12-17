package com.norako.fracturia.client.advancement.background;

import com.norako.fracturia.client.advancement.ui.UiRect;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * Particules ambiantes légères. Leur position est calculée à partir du temps écoulé (aucun objet
 * créé pendant le rendu) ; elles bouclent sur la zone de l'arbre et suivent un peu la caméra.
 */
public final class AmbientParticles {
	public static final int MAX = 48;

	private final float[] startX = new float[MAX];
	private final float[] startY = new float[MAX];
	private final float[] depth = new float[MAX];
	private final float[] phase = new float[MAX];
	private final boolean[] alt = new boolean[MAX];
	private ParticleStyle style;
	private float time;

	public AmbientParticles() {
		RandomSource random = RandomSource.create(0x5EEDL);
		for (int i = 0; i < MAX; i++) {
			startX[i] = random.nextFloat();
			startY[i] = random.nextFloat();
			depth[i] = 0.4f + random.nextFloat() * 0.6f;
			phase[i] = random.nextFloat() * Mth.TWO_PI;
			alt[i] = random.nextFloat() < 0.35f;
		}
	}

	public void setStyle(ParticleStyle style) {
		this.style = style;
	}

	public void tick(float dt) {
		time += dt;
		// Repart de zéro de temps en temps pour garder une bonne précision des flottants.
		if (time > 3600.0f) {
			time -= 3600.0f;
		}
	}

	/**
	 * @param shiftX déplacement de la caméra depuis son point de départ, en pixels d'interface
	 * @param shiftY idem, à la verticale
	 * @param alpha  opacité globale (fondu entre catégories)
	 */
	public void extract(GuiGraphicsExtractor graphics, UiRect clip, float shiftX, float shiftY, float alpha) {
		if (style == null || clip.width() <= 0 || clip.height() <= 0) {
			return;
		}
		int count = Math.min(MAX, style.count());
		float width = clip.width();
		float height = clip.height();
		for (int i = 0; i < count; i++) {
			float d = depth[i];
			float x = startX[i] + (style.speedX() * d * time - shiftX * style.depth() * d
				+ Mth.sin(time * 0.7f + phase[i]) * style.wobble()) / width;
			float y = startY[i] + (style.speedY() * d * time - shiftY * style.depth() * d) / height;
			x -= Mth.floor(x);
			y -= Mth.floor(y);
			float a = alpha * (0.35f + 0.65f * d);
			if (style.twinkle()) {
				a *= 0.45f + 0.55f * (0.5f + 0.5f * Mth.sin(time * 2.3f + phase[i] * 3.0f));
			}
			int px = clip.x() + (int) (x * width);
			int py = clip.y() + (int) (y * height);
			int size = d > 0.8f ? 2 : 1;
			graphics.fill(px, py, px + size, py + size, ARGB.multiplyAlpha(alt[i] ? style.altColor() : style.color(), a));
		}
	}
}
