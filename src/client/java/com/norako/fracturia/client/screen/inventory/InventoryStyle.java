package com.norako.fracturia.client.screen.inventory;

import com.norako.fracturia.client.dimension.sift.forge.SoulForgeScreen;
import com.norako.fracturia.client.screen.container.ContainerStyle;
import com.norako.fracturia.client.ui.UiRect;
import com.norako.fracturia.client.ui.UiSprites;
import com.norako.fracturia.client.ui.background.MenuSky;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.ARGB;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;

/**
 * Habillage Fracturia de l'inventaire de survie : voile violet sur le monde, panneau au cadre
 * violet, cases sombres creusées, survol doré ({@link SlotHover}) et personnage sur son socle
 * ({@link PlayerPedestal}). La grille, les cases et tout le fonctionnement restent ceux de
 * Minecraft : seul le décor dessiné sous les objets change.
 */
public final class InventoryStyle {
	/** Couleur du titre « Artisanat » (doré, comme les titres des menus). */
	public static final int LABEL_COLOR = 0xFFF3D68A;
	private static final int DIVIDER = 0x6E58B8;
	private static final int GEM = 0xFFF3D68A;
	private static final int GEM_DARK = 0xFF1A1030;
	/** Zone du personnage dans l'image de 176 x 166 de Minecraft. */
	private static final UiRect PLAYER_WINDOW = new UiRect(26, 8, 49, 70);
	/** Flèche entre la grille 2 x 2 et le résultat. */
	private static final int ARROW_X = 135;
	private static final int ARROW_Y = 30;
	/** Ligne qui sépare le haut (personnage, artisanat) des 36 cases du sac. */
	private static final int DIVIDER_Y = 81;

	private InventoryStyle() {
	}

	/** Vrai si l'écran prend l'habillage : inventaire de survie, mode créatif, Forge d'âmes et conteneurs ({@link ContainerStyle}). */
	public static boolean styles(Screen screen) {
		return screen instanceof InventoryScreen || screen instanceof CreativeModeInventoryScreen || screen instanceof SoulForgeScreen
			|| ContainerStyle.styles(screen);
	}

	/** Tout le fond de l'inventaire, à la place de la texture de Minecraft. */
	public static void extractBackground(GuiGraphicsExtractor graphics, Screen screen, AbstractContainerMenu menu,
		int left, int top, int imageWidth, int imageHeight) {
		MenuSky.extractVeil(graphics, screen.width, screen.height);
		UiSprites.draw(graphics, UiSprites.PANEL, new UiRect(left, top, imageWidth, imageHeight));
		divider(graphics, left + 7, left + imageWidth - 7, top + DIVIDER_Y);
		for (int i = 0; i < menu.slots.size(); i++) {
			Slot slot = menu.slots.get(i);
			if (slot.isActive()) {
				graphics.blitSprite(RenderPipelines.GUI_TEXTURED, slot instanceof ResultSlot ? InventorySprites.SLOT_RESULT : InventorySprites.SLOT,
					left + slot.x - 1, top + slot.y - 1, 18, 18);
			}
		}
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, InventorySprites.CRAFT_ARROW, left + ARROW_X, top + ARROW_Y, 16, 13);
		PlayerPedestal.extract(graphics, playerWindow(left, top), PlayerPedestal.LARGE);
	}

	/** Zone du personnage en coordonnées d'écran (là où Minecraft le dessine). */
	public static UiRect playerWindow(int left, int top) {
		return new UiRect(left + PLAYER_WINDOW.x(), top + PLAYER_WINDOW.y(), PLAYER_WINDOW.width(), PLAYER_WINDOW.height());
	}

	/** Fine ligne violette qui s'efface vers les bords, avec une gemme dorée au milieu. */
	private static void divider(GuiGraphicsExtractor graphics, int x0, int x1, int y) {
		int center = (x0 + x1) / 2;
		int half = center - x0;
		for (int x = x0; x < x1; x++) {
			float t = 1.0f - Math.abs(x - center) / (float) half;
			graphics.fill(x, y, x + 1, y + 1, ARGB.color(0.75f * t, DIVIDER));
		}
		graphics.fill(center - 2, y - 1, center + 2, y + 2, GEM_DARK);
		graphics.fill(center - 1, y - 2, center + 1, y + 3, GEM_DARK);
		graphics.fill(center - 1, y - 1, center + 1, y + 2, GEM);
		graphics.fill(center - 2, y, center + 2, y + 1, GEM);
	}
}
