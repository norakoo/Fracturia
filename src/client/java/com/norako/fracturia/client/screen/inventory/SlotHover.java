package com.norako.fracturia.client.screen.inventory;

import com.norako.fracturia.client.ui.UiAnimation;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.ARGB;
import net.minecraft.world.inventory.Slot;
import org.jspecify.annotations.Nullable;

/**
 * Survol doré des cases : un léger reflet sous l'objet et un liseré doré par-dessus, qui
 * s'allument en fondu. La case quittée s'éteint en fondu elle aussi, pour que le survol
 * « glisse » d'une case à l'autre au lieu de sauter.
 */
public final class SlotHover {
	private static final float FADE_IN = 22.0f;
	private static final float FADE_OUT = 14.0f;
	private static final int BACK_COLOR = 0xF3D68A;
	private static final float BACK_ALPHA = 0.16f;

	private static final UiAnimation.FrameClock CLOCK = new UiAnimation.FrameClock();
	private static @Nullable Slot current;
	private static float currentAlpha;
	private static @Nullable Slot previous;
	private static float previousAlpha;

	private SlotHover() {
	}

	/** Met à jour le fondu (une fois par image) et dessine le reflet sous les objets. */
	public static void extractBack(GuiGraphicsExtractor graphics, @Nullable Slot hovered) {
		float dt = CLOCK.tick();
		if (hovered != current) {
			if (current != null && currentAlpha > previousAlpha) {
				previous = current;
				previousAlpha = currentAlpha;
			}
			current = hovered;
			currentAlpha = hovered == previous ? previousAlpha : 0.0f;
			if (hovered == previous) {
				previous = null;
				previousAlpha = 0.0f;
			}
		}
		if (current != null) {
			currentAlpha = UiAnimation.approach(currentAlpha, 1.0f, FADE_IN, dt);
		}
		previousAlpha = UiAnimation.approach(previousAlpha, 0.0f, FADE_OUT, dt);
		if (previousAlpha < 0.02f) {
			previous = null;
		}
		back(graphics, previous, previousAlpha);
		back(graphics, current, currentAlpha);
	}

	/** Dessine le liseré doré par-dessus les objets. */
	public static void extractFront(GuiGraphicsExtractor graphics) {
		front(graphics, previous, previousAlpha);
		front(graphics, current, currentAlpha);
	}

	/** Oublie le survol (à l'ouverture d'un écran), pour ne pas voir s'éteindre une case d'avant. */
	public static void reset() {
		current = null;
		previous = null;
		currentAlpha = 0.0f;
		previousAlpha = 0.0f;
	}

	private static void back(GuiGraphicsExtractor graphics, @Nullable Slot slot, float alpha) {
		if (slot != null && slot.isHighlightable() && alpha > 0.01f) {
			graphics.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, ARGB.color(BACK_ALPHA * alpha, BACK_COLOR));
		}
	}

	private static void front(GuiGraphicsExtractor graphics, @Nullable Slot slot, float alpha) {
		if (slot != null && slot.isHighlightable() && alpha > 0.01f) {
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, InventorySprites.SLOT_HIGHLIGHT, slot.x - 2, slot.y - 2, 20, 20, alpha);
		}
	}
}
