package com.norako.fracturia.client.hud;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.client.inventory.InventorySprites;
import com.norako.fracturia.client.ui.UiAnimation;
import com.norako.fracturia.client.ui.UiSprites;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;

/**
 * Barre d'objets (hotbar) façon Fracturia : un panneau violet sombre, neuf cases creusées comme
 * dans l'inventaire, et un cadre doré qui glisse d'une case à l'autre au lieu de sauter.
 *
 * <p>Minecraft garde toute sa logique (objets, animation de ramassage, main secondaire,
 * indicateur d'attaque) : on remplace seulement les trois sprites de fond, que le mixin
 * {@code HudHotbarMixin} détourne vers {@link #blit}.
 */
public final class HotbarStyle {
	private static final Identifier VANILLA_HOTBAR = Identifier.withDefaultNamespace("hud/hotbar");
	private static final Identifier VANILLA_SELECTION = Identifier.withDefaultNamespace("hud/hotbar_selection");
	private static final Identifier VANILLA_OFFHAND_LEFT = Identifier.withDefaultNamespace("hud/hotbar_offhand_left");
	private static final Identifier VANILLA_OFFHAND_RIGHT = Identifier.withDefaultNamespace("hud/hotbar_offhand_right");

	private static final Identifier GLOW = Fracturia.id("textures/gui/firmament/glow.png");
	private static final int GLOW_TEXTURE = 64;
	private static final int GLOW_COLOR = 0xF3D68A;
	private static final int SELECTED_BACK = 0xF3D68A;

	/** Vitesse du glissement du cadre (1/s) ; au-delà de 4 cases d'écart (molette qui boucle), il saute. */
	private static final float GLIDE_SPEED = 26.0f;
	private static final int MAX_GLIDE = 4 * 20;

	private static final UiAnimation.FrameClock CLOCK = new UiAnimation.FrameClock();
	private static float shownX = Float.NaN;
	private static int lastScreenX = Integer.MIN_VALUE;

	private HotbarStyle() {
	}

	/**
	 * Remplace un sprite de la barre : renvoie {@code false} si le sprite n'est pas l'un des nôtres
	 * (indicateur d'attaque...), et il faut alors le dessiner normalement.
	 */
	public static boolean blit(GuiGraphicsExtractor graphics, Identifier sprite, int x, int y, int width, int height) {
		if (sprite.equals(VANILLA_HOTBAR)) {
			bar(graphics, x, y);
			return true;
		}
		if (sprite.equals(VANILLA_SELECTION)) {
			// Minecraft place ce sprite de 24 x 23 à 1 px au-dessus et à gauche de la case.
			selection(graphics, x + 1, y + 1);
			return true;
		}
		if (sprite.equals(VANILLA_OFFHAND_LEFT)) {
			// Sprite de 29 x 24 ; l'objet est dessiné à x + 3.
			offhand(graphics, x, y + 1);
			return true;
		}
		if (sprite.equals(VANILLA_OFFHAND_RIGHT)) {
			// L'objet est dessiné à x + 10.
			offhand(graphics, x + 7, y + 1);
			return true;
		}
		return false;
	}

	/** Le panneau de 182 x 22 et ses neuf cases. */
	private static void bar(GuiGraphicsExtractor graphics, int x, int y) {
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, UiSprites.PANEL, x, y, 182, 22);
		for (int i = 0; i < 9; i++) {
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, InventorySprites.SLOT, x + 2 + i * 20, y + 2, 18, 18);
		}
	}

	/** Panneau de 22 x 22 avec une case, pour la main secondaire. */
	private static void offhand(GuiGraphicsExtractor graphics, int x, int y) {
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, UiSprites.PANEL, x, y, 22, 22);
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, InventorySprites.SLOT, x + 2, y + 2, 18, 18);
	}

	/**
	 * Le cadre doré de la case choisie. {@code x}/{@code y} = coin du panneau au-dessus de la case
	 * visée (la case fait 18 px à +2, le cadre 22 px l'entoure).
	 */
	private static void selection(GuiGraphicsExtractor graphics, int x, int y) {
		float dt = CLOCK.tick();
		int screenX = graphics.guiWidth();
		if (Float.isNaN(shownX) || screenX != lastScreenX || Math.abs(shownX - x) > MAX_GLIDE) {
			shownX = x;
		} else {
			shownX = UiAnimation.approach(shownX, x, GLIDE_SPEED, dt);
			if (Math.abs(shownX - x) < 0.3f) {
				shownX = x;
			}
		}
		lastScreenX = screenX;
		int sx = Math.round(shownX);

		// Halo doré qui respire doucement derrière la case.
		float pulse = 0.5f + 0.5f * Mth.sin((Util.getMillis() % 3000L) / 3000.0f * Mth.TWO_PI);
		int glowSize = 40;
		graphics.blit(RenderPipelines.GUI_TEXTURED, GLOW, sx + 11 - glowSize / 2, y + 11 - glowSize / 2, 0.0f, 0.0f,
			glowSize, glowSize, GLOW_TEXTURE, GLOW_TEXTURE, GLOW_TEXTURE, GLOW_TEXTURE,
			ARGB.color(0.18f + 0.10f * pulse, GLOW_COLOR));

		// Reflet chaud au fond de la case, sous l'objet.
		graphics.fill(sx + 3, y + 3, sx + 19, y + 19, ARGB.color(0.16f, SELECTED_BACK));

		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HudSprites.HOTBAR_SELECTION,
			sx, y - HudSprites.SELECTION_GEM, HudSprites.SELECTION_WIDTH, HudSprites.SELECTION_HEIGHT);
	}
}
