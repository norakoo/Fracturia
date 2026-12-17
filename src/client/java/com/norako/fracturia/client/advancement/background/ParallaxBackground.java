package com.norako.fracturia.client.advancement.background;

import com.norako.fracturia.client.advancement.ui.UiAnimation;
import com.norako.fracturia.client.advancement.ui.UiRect;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

/**
 * Arrière-plan vivant de la zone de l'arbre : ciel, plans de parallaxe qui suivent la caméra
 * plus ou moins vite selon leur profondeur, particules, et fondu quand on change de catégorie.
 */
public final class ParallaxBackground {
	private static final float FADE_SPEED = 7.0f;
	/** Décalage vertical maximal des plans, pour qu'aucun vide n'apparaisse sous eux. */
	private static final int VERTICAL_RANGE = 6;
	private static final float VERTICAL_FACTOR = 0.25f;

	private final Slot current = new Slot();
	private final Slot previous = new Slot();
	private float fade = 1.0f;
	private float anchorX;
	private float anchorY;

	/**
	 * Change d'ambiance (rien ne se passe si c'est déjà la bonne). La position de la caméra à ce
	 * moment sert de référence à la parallaxe.
	 *
	 * @param instant sans fondu (à l'ouverture du menu)
	 */
	public void setTheme(CategoryTheme theme, float cameraX, float cameraY, boolean instant) {
		if (theme == current.theme) {
			return;
		}
		anchorX = cameraX;
		anchorY = cameraY;
		if (!instant && current.theme != null) {
			previous.copyFrom(current);
			fade = 0.0f;
		} else {
			previous.theme = null;
			fade = 1.0f;
		}
		current.theme = theme;
		current.particles.setStyle(theme.particles());
	}

	public void tick(float dt) {
		fade = UiAnimation.approach(fade, 1.0f, FADE_SPEED, dt);
		if (fade > 0.995f) {
			fade = 1.0f;
			previous.theme = null;
		}
		current.particles.tick(dt);
		if (previous.theme != null) {
			previous.particles.tick(dt);
		}
	}

	/** Dessine le fond dans {@code clip} (le découpage doit déjà être actif). */
	public void extract(GuiGraphicsExtractor graphics, UiRect clip, float cameraX, float cameraY) {
		extract(graphics, clip, cameraX, cameraY, 1.0f);
	}

	/**
	 * Dessine le fond avec une opacité globale. Redessiné par-dessus l'arbre avec une opacité qui
	 * baisse, il fait apparaître l'arbre en fondu sans assombrir le décor.
	 */
	public void extract(GuiGraphicsExtractor graphics, UiRect clip, float cameraX, float cameraY, float alpha) {
		if (current.theme == null || alpha <= 0.0f) {
			return;
		}
		float shiftX = cameraX - anchorX;
		float shiftY = cameraY - anchorY;
		if (previous.theme != null) {
			extractTheme(graphics, previous, clip, shiftX, shiftY, alpha);
		}
		extractTheme(graphics, current, clip, shiftX, shiftY, fade * alpha);
		graphics.fill(clip.x(), clip.y(), clip.right(), clip.bottom(), ARGB.multiplyAlpha(current.theme.veil(), alpha));
	}

	private static void extractTheme(GuiGraphicsExtractor graphics, Slot slot, UiRect clip, float shiftX, float shiftY, float alpha) {
		CategoryTheme theme = slot.theme;
		graphics.fillGradient(clip.x(), clip.y(), clip.right(), clip.bottom(),
			ARGB.color(alpha, theme.skyTop()), ARGB.color(alpha, theme.skyBottom()));
		int color = ARGB.white(alpha);
		List<ParallaxLayer> layers = theme.layers();
		for (int i = 0; i < layers.size(); i++) {
			extractLayer(graphics, layers.get(i), clip, shiftX, shiftY, color);
		}
		slot.particles.extract(graphics, clip, shiftX, shiftY, alpha);
	}

	/** Un plan : agrandi d'un facteur entier (jamais étiré), répété à l'horizontale, posé en bas. */
	private static void extractLayer(GuiGraphicsExtractor graphics, ParallaxLayer layer, UiRect clip, float shiftX, float shiftY, int color) {
		int scale = Math.max(1, Math.round(clip.height() / (float) layer.displayHeight()));
		int width = layer.displayWidth() * scale;
		int height = layer.displayHeight() * scale;

		int offsetX = Math.floorMod(Math.round(-shiftX * layer.depth()), width);
		int offsetY = VERTICAL_RANGE + Mth.clamp(Math.round(-shiftY * layer.depth() * VERTICAL_FACTOR), -VERTICAL_RANGE, VERTICAL_RANGE);
		int y = clip.bottom() - height + offsetY;
		for (int x = clip.x() + offsetX - width; x < clip.right(); x += width) {
			graphics.blit(RenderPipelines.GUI_TEXTURED, layer.texture(), x, y, 0.0f, 0.0f, width, height,
				layer.textureWidth(), layer.textureHeight(), layer.textureWidth(), layer.textureHeight(), color);
		}
	}

	/** Une ambiance affichée, avec ses propres particules. */
	private static final class Slot {
		private CategoryTheme theme;
		private AmbientParticles particles = new AmbientParticles();

		private void copyFrom(Slot other) {
			theme = other.theme;
			AmbientParticles swap = particles;
			particles = other.particles;
			other.particles = swap;
		}
	}
}
