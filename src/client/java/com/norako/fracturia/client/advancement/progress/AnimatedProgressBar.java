package com.norako.fracturia.client.advancement.progress;

import com.norako.fracturia.client.advancement.ui.FracturiaUiSprites;
import com.norako.fracturia.client.advancement.ui.UiAnimation;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.ARGB;

/**
 * Barre de progression animée : la valeur affichée glisse en douceur vers la vraie valeur
 * (au temps réel écoulé, pas aux images). Une lueur suit le bout de la barre pendant qu'elle bouge.
 *
 * <p>Le remplissage n'est jamais étiré : il est dessiné sur toute la largeur puis découpé
 * (clipping) à la longueur voulue. Il devient doré à 100 %.
 */
public final class AnimatedProgressBar {
	private static final float SPEED = 5.0f;
	private static final int GLEAM_COLOR = 0xFFF1EDFF;

	private float shown;
	private float target;

	/** Nouvelle valeur cible, entre 0 et 1. */
	public void setTarget(float ratio) {
		target = Math.clamp(ratio, 0.0f, 1.0f);
	}

	/** Saute directement à une valeur, sans animation. */
	public void snapTo(float ratio) {
		target = Math.clamp(ratio, 0.0f, 1.0f);
		shown = target;
	}

	public void tick(float dt) {
		shown = UiAnimation.approach(shown, target, SPEED, dt);
		if (Math.abs(shown - target) < 0.0005f) {
			shown = target;
		}
	}

	/** Valeur affichée en ce moment (pour le pourcentage animé). */
	public float shown() {
		return shown;
	}

	public void extract(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, FracturiaUiSprites.PROGRESS_BACK, x, y, width, height);
		int inner = width - 2;
		int filled = Math.round(inner * shown);
		if (filled <= 0) {
			return;
		}
		boolean complete = target >= 1.0f && shown >= 0.999f;
		graphics.enableScissor(x, y, x + 1 + filled, y + height);
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED,
			complete ? FracturiaUiSprites.PROGRESS_FILL_COMPLETE : FracturiaUiSprites.PROGRESS_FILL, x, y, width, height);
		graphics.disableScissor();

		// Lueur au bout de la barre, qui s'efface quand la barre atteint sa valeur.
		float moving = Math.min(1.0f, Math.abs(target - shown) * 20.0f);
		if (moving > 0.02f && filled < inner) {
			graphics.fill(x + filled, y + 1, x + filled + 1, y + height - 1, ARGB.multiplyAlpha(GLEAM_COLOR, moving));
		}
	}
}
