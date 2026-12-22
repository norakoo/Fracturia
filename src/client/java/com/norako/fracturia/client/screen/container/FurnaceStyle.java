package com.norako.fracturia.client.screen.container;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.client.screen.inventory.InventorySprites;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.inventory.AbstractFurnaceMenu;

/**
 * Four, fumoir et haut-fourneau : une flamme violette et dorée qui se vide au fil du combustible
 * (avec un halo qui respire tant qu'elle brûle) et une flèche qui se remplit d'or pendant la
 * cuisson. Les valeurs viennent du menu de Minecraft, rien d'autre ne change.
 */
public final class FurnaceStyle {
	private static final Identifier GLOW = Fracturia.id("textures/gui/firmament/glow.png");
	private static final int GLOW_TEXTURE = 64;
	private static final int GLOW_SIZE = 34;
	private static final int GLOW_COLOR = 0xC87CE8;
	private static final int FLAME = 14;
	private static final int ARROW_WIDTH = 16;
	private static final int ARROW_HEIGHT = 13;
	/** Position de la flamme dans l'image de 176 x 166 de Minecraft (entre les deux cases). */
	private static final int FLAME_X = 57;
	private static final int FLAME_Y = 36;

	private FurnaceStyle() {
	}

	/**
	 * @param arrowX coin haut gauche de la flèche, en coordonnées d'écran
	 * @param arrowY coin haut gauche de la flèche, en coordonnées d'écran
	 */
	public static void extract(GuiGraphicsExtractor graphics, AbstractFurnaceMenu menu, int left, int top, int arrowX, int arrowY) {
		int flameX = left + FLAME_X;
		int flameY = top + FLAME_Y;
		if (menu.isLit()) {
			float time = (Util.getMillis() % 600_000L) / 1000.0f;
			float pulse = 0.5f + 0.5f * Mth.sin(time * 2.4f);
			int size = GLOW_SIZE + Math.round(4 * pulse);
			graphics.blit(RenderPipelines.GUI_TEXTURED, GLOW, flameX + FLAME / 2 - size / 2, flameY + FLAME / 2 - size / 2, 0.0f, 0.0f,
				size, size, GLOW_TEXTURE, GLOW_TEXTURE, GLOW_TEXTURE, GLOW_TEXTURE, ARGB.color(0.40f + 0.20f * pulse, GLOW_COLOR));
		}
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, FurnaceSprites.FLAME_BACK, flameX, flameY, FLAME, FLAME);
		if (menu.isLit()) {
			// Comme Minecraft : la flamme baisse par le haut quand le combustible s'use.
			int visible = Mth.ceil(menu.getLitProgress() * (FLAME - 1)) + 1;
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, FurnaceSprites.FLAME_FILL, FLAME, FLAME, 0, FLAME - visible,
				flameX, flameY + FLAME - visible, FLAME, visible);
		}

		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, FurnaceSprites.ARROW_BACK, arrowX, arrowY, ARROW_WIDTH, ARROW_HEIGHT);
		int filled = Mth.ceil(menu.getBurnProgress() * ARROW_WIDTH);
		if (filled > 0) {
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, InventorySprites.CRAFT_ARROW, ARROW_WIDTH, ARROW_HEIGHT, 0, 0,
				arrowX, arrowY, filled, ARROW_HEIGHT);
		}
	}

	/** Sprites des fours ({@code textures/gui/sprites/inventory/...}). */
	private static final class FurnaceSprites {
		/** Flamme éteinte et flamme allumée, 14 x 14. */
		static final Identifier FLAME_BACK = Fracturia.id("inventory/flame_back");
		static final Identifier FLAME_FILL = Fracturia.id("inventory/flame_fill");
		/** Flèche de cuisson vide, 16 x 13 (la pleine est la flèche d'artisanat dorée). */
		static final Identifier ARROW_BACK = Fracturia.id("inventory/burn_arrow_back");
	}
}
