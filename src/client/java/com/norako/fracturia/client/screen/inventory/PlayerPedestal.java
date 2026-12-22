package com.norako.fracturia.client.screen.inventory;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.client.ui.UiRect;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;

/**
 * Fenêtre du personnage dans l'inventaire : un fond sombre creusé, un halo violet qui respire
 * derrière le joueur, un socle éclairé sous ses pieds et quelques éclats qui en montent. Le
 * personnage lui-même est dessiné par Minecraft par-dessus.
 */
public final class PlayerPedestal {
	private static final Identifier GLOW = Fracturia.id("textures/gui/firmament/glow.png");
	private static final int GLOW_TEXTURE = 64;
	private static final int BACK_TOP = 0xF0080512;
	private static final int BACK_BOTTOM = 0xF01C1036;
	private static final int RIM_DARK = 0xFF04030A;
	private static final int RIM_LIGHT = 0xFF423470;
	private static final int GLOW_COLOR = 0x8C6FE0;
	private static final int MOTE_LILAC = 0xB79CFF;
	private static final int MOTE_GOLD = 0xF3D68A;
	private static final int MOTES = 7;
	private static final float MOTE_LIFE = 3.2f;

	/** Socle de l'inventaire de survie (personnage de 30 px). */
	public static final Size LARGE = new Size(InventorySprites.PEDESTAL, 48, 14, 1, 60);
	/** Socle de l'onglet Inventaire du mode créatif (personnage de 20 px). */
	public static final Size SMALL = new Size(InventorySprites.PEDESTAL_SMALL, 32, 10, 0, 40);

	private PlayerPedestal() {
	}

	/**
	 * Taille du socle.
	 *
	 * @param bottomMargin écart entre le bas du socle et le bas de la fenêtre
	 * @param glowSize taille du halo
	 */
	public record Size(Identifier sprite, int width, int height, int bottomMargin, int glowSize) {
	}

	/** @param window la zone du personnage, en coordonnées d'écran */
	public static void extract(GuiGraphicsExtractor graphics, UiRect window, Size size) {
		float time = (Util.getMillis() % 600_000L) / 1000.0f;
		int x0 = window.x();
		int y0 = window.y();
		int x1 = window.right();
		int y1 = window.bottom();

		graphics.fillGradient(x0, y0, x1, y1, BACK_TOP, BACK_BOTTOM);
		graphics.fill(x0, y0, x1, y0 + 1, RIM_DARK);
		graphics.fill(x0, y0, x0 + 1, y1, RIM_DARK);
		graphics.fill(x0 + 1, y1 - 1, x1, y1, RIM_LIGHT);
		graphics.fill(x1 - 1, y0 + 1, x1, y1, RIM_LIGHT);

		int pedestalX = window.centerX() - size.width() / 2;
		int pedestalY = y1 - size.height() - size.bottomMargin();
		graphics.enableScissor(x0 + 1, y0 + 1, x1 - 1, y1 - 1);
		float pulse = 0.5f + 0.5f * Mth.sin(time * 1.8f);
		int glowSize = size.glowSize() + Math.round(size.glowSize() * 0.1f * pulse);
		int glowCenterY = pedestalY - size.glowSize() / 4;
		graphics.blit(RenderPipelines.GUI_TEXTURED, GLOW, window.centerX() - glowSize / 2, glowCenterY - glowSize / 2, 0.0f, 0.0f,
			glowSize, glowSize, GLOW_TEXTURE, GLOW_TEXTURE, GLOW_TEXTURE, GLOW_TEXTURE, ARGB.color(0.38f + 0.17f * pulse, GLOW_COLOR));
		motes(graphics, window, pedestalY + size.height() / 3, size.width() * 3 / 4, time);
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, size.sprite(), pedestalX, pedestalY, size.width(), size.height());
		graphics.disableScissor();
	}

	/** Éclats qui montent du socle et s'effacent, toujours les mêmes trajectoires (aucune allocation). */
	private static void motes(GuiGraphicsExtractor graphics, UiRect window, int startY, int spread, float time) {
		int travel = startY - window.y() - 10;
		for (int i = 0; i < MOTES; i++) {
			float phase = (time / MOTE_LIFE + i * 0.618f) % 1.0f;
			float sway = Mth.sin(time * 1.3f + i * 2.1f) * 2.0f;
			int x = window.centerX() - spread / 2 + Math.floorMod(i * 37 + 5, spread) + Math.round(sway);
			int y = startY - Math.round(phase * travel);
			float alpha = Mth.sin(phase * Mth.PI) * 0.85f;
			graphics.fill(x, y, x + 1, y + 1, ARGB.color(alpha, i % 3 == 0 ? MOTE_GOLD : MOTE_LILAC));
		}
	}
}
