package com.norako.fracturia.client.screen.container;

import com.norako.fracturia.client.screen.inventory.InventorySprites;
import com.norako.fracturia.client.ui.UiRect;
import com.norako.fracturia.client.ui.UiSprites;
import com.norako.fracturia.client.ui.background.MenuSky;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractFurnaceScreen;
import net.minecraft.client.gui.screens.inventory.BeaconScreen;
import net.minecraft.client.gui.screens.inventory.BrewingStandScreen;
import net.minecraft.client.gui.screens.inventory.CartographyTableScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.CrafterScreen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.inventory.DispenserScreen;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.client.gui.screens.inventory.GrindstoneScreen;
import net.minecraft.client.gui.screens.inventory.HopperScreen;
import net.minecraft.client.gui.screens.inventory.ItemCombinerScreen;
import net.minecraft.client.gui.screens.inventory.LoomScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.client.gui.screens.inventory.StonecutterScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.FurnaceResultSlot;
import net.minecraft.world.inventory.NonInteractiveResultSlot;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;

/**
 * Habillage Fracturia des conteneurs simples : coffres (simple, double, tonneau, coffre de
 * l'Ender), boîtes de Shulker, entonnoir, distributeur, dropper, établi, fours ({@link FurnaceStyle})
 * et toutes les stations : enclume, forgeron, meule, enchantement, alambic, balise, tailleur de
 * pierre, métier à tisser, cartographie et crafter ({@link StationStyle}, {@link StationSprites}).
 *
 * <p>Même recette que l'inventaire : voile violet, panneau, cases sombres et survol doré. Les
 * cases du conteneur sont posées dans un « bac » creusé qui les sépare du sac du joueur. Le bac
 * prend la couleur du {@link ContainerTheme} (violet, End, couleur de la Shulker). Tout est
 * placé d'après les cases du menu : aucune position n'est écrite en dur, sauf la flèche.
 */
public final class ContainerStyle {
	private static final int TRAY_FILL = 0xB00A0616;
	private static final int TRAY_SHADOW = 0xFF04030A;
	private static final int MOTES = 9;
	private static final float MOTE_LIFE = 4.0f;
	/** Position de la dernière flèche dessinée (pour poser la croix d'erreur des stations dessus). */
	private static int arrowX;
	private static int arrowY;

	private ContainerStyle() {
	}

	/** Vrai si l'écran prend cet habillage. */
	public static boolean styles(Screen screen) {
		return screen instanceof ContainerScreen || screen instanceof AbstractFurnaceScreen<?> || screen instanceof ShulkerBoxScreen || screen instanceof HopperScreen
			|| screen instanceof DispenserScreen || screen instanceof CraftingScreen || screen instanceof GrindstoneScreen
			|| screen instanceof ItemCombinerScreen<?> || screen instanceof EnchantmentScreen || screen instanceof BrewingStandScreen
			|| screen instanceof BeaconScreen || screen instanceof StonecutterScreen || screen instanceof LoomScreen
			|| screen instanceof CartographyTableScreen || screen instanceof CrafterScreen;
	}

	/** Tout le fond du conteneur, à la place de la texture de Minecraft. */
	public static void extractBackground(GuiGraphicsExtractor graphics, Screen screen, AbstractContainerMenu menu,
		int left, int top, int imageWidth, int imageHeight) {
		ContainerTheme theme = ContainerTheme.of(screen);
		MenuSky.extractVeil(graphics, screen.width, screen.height);
		UiRect panel = new UiRect(left, top, imageWidth, imageHeight);
		UiSprites.draw(graphics, UiSprites.PANEL, panel);
		if (theme.panelShade() != 0) {
			graphics.fill(panel.x() + 3, panel.y() + 3, panel.right() - 3, panel.bottom() - 3, theme.panelShade());
		}

		UiRect tray = StationStyle.hasTray(menu) ? trayBounds(menu, left, top) : null;
		if (tray != null) {
			tray(graphics, tray, theme);
		}
		int stationResult = StationStyle.resultSlot(menu);
		Slot result = null;
		for (int i = 0; i < menu.slots.size(); i++) {
			Slot slot = menu.slots.get(i);
			if (!slot.isActive()) {
				continue;
			}
			boolean isResult = isResult(slot, i, stationResult);
			if (isResult) {
				result = slot;
			}
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, isResult ? InventorySprites.SLOT_RESULT : InventorySprites.SLOT,
				left + slot.x - 1, top + slot.y - 1, 18, 18);
		}
		if (result != null && tray != null && StationStyle.hasArrow(menu)) {
			// Flèche entre le bac et le résultat, centrée dans l'espace libre.
			arrowX = (tray.right() + left + result.x - 1) / 2 - 8;
			arrowY = top + result.y + 2;
			if (menu instanceof AbstractFurnaceMenu furnace) {
				FurnaceStyle.extract(graphics, furnace, left, top, arrowX, arrowY);
			} else {
				graphics.blitSprite(RenderPipelines.GUI_TEXTURED, InventorySprites.CRAFT_ARROW, arrowX, arrowY, 16, 13);
			}
		}
		StationStyle.extract(graphics, menu, left, top);
		if (theme.motes() && tray != null) {
			motes(graphics, tray, theme);
		}
	}

	/** Coin haut gauche de la flèche (16 x 13) dessinée à l'image en cours. */
	public static int arrowX() {
		return arrowX;
	}

	public static int arrowY() {
		return arrowY;
	}

	private static boolean isResult(Slot slot, int index, int stationResult) {
		return slot instanceof ResultSlot || slot instanceof FurnaceResultSlot || slot instanceof NonInteractiveResultSlot
			|| index == stationResult;
	}

	/** Rectangle qui entoure les cases du conteneur (ni le sac du joueur, ni la case résultat). */
	private static UiRect trayBounds(AbstractContainerMenu menu, int left, int top) {
		int stationResult = StationStyle.resultSlot(menu);
		int minX = Integer.MAX_VALUE;
		int minY = Integer.MAX_VALUE;
		int maxX = Integer.MIN_VALUE;
		int maxY = Integer.MIN_VALUE;
		for (int i = 0; i < menu.slots.size(); i++) {
			Slot slot = menu.slots.get(i);
			if (!slot.isActive() || slot.container instanceof Inventory || isResult(slot, i, stationResult)) {
				continue;
			}
			minX = Math.min(minX, slot.x);
			minY = Math.min(minY, slot.y);
			maxX = Math.max(maxX, slot.x + 16);
			maxY = Math.max(maxY, slot.y + 16);
		}
		if (minX == Integer.MAX_VALUE) {
			return null;
		}
		return new UiRect(left + minX - 2, top + minY - 2, maxX - minX + 4, maxY - minY + 4);
	}

	/** Zone creusée violette, comme le bac (recettes, motifs, rails…). */
	static void recess(GuiGraphicsExtractor graphics, UiRect rect) {
		tray(graphics, rect, ContainerTheme.DEFAULT);
	}

	/** Bac creusé : fond sombre, ombre en haut à gauche, liseré de couleur en bas à droite et halo autour. */
	private static void tray(GuiGraphicsExtractor graphics, UiRect tray, ContainerTheme theme) {
		int x0 = tray.x();
		int y0 = tray.y();
		int x1 = tray.right();
		int y1 = tray.bottom();
		int glow = ARGB.color(0.35f, theme.accent());
		graphics.fill(x0 - 1, y0 - 1, x1 + 1, y0, glow);
		graphics.fill(x0 - 1, y1, x1 + 1, y1 + 1, glow);
		graphics.fill(x0 - 1, y0, x0, y1, glow);
		graphics.fill(x1, y0, x1 + 1, y1, glow);
		graphics.fill(x0, y0, x1, y1, TRAY_FILL);
		graphics.fill(x0, y0, x1, y0 + 1, TRAY_SHADOW);
		graphics.fill(x0, y0, x0 + 1, y1, TRAY_SHADOW);
		int rim = ARGB.color(0.85f, theme.accent());
		graphics.fill(x0 + 1, y1 - 1, x1, y1, rim);
		graphics.fill(x1 - 1, y0 + 1, x1, y1 - 1, rim);
	}

	/** Éclats qui montent lentement dans le bac, par-dessus le fond des cases et sous les objets. */
	private static void motes(GuiGraphicsExtractor graphics, UiRect tray, ContainerTheme theme) {
		float time = (Util.getMillis() % 600_000L) / 1000.0f;
		int travel = tray.height() - 4;
		int spread = tray.width() - 6;
		for (int i = 0; i < MOTES; i++) {
			float phase = (time / MOTE_LIFE + i * 0.618f) % 1.0f;
			float sway = Mth.sin(time * 1.1f + i * 2.3f) * 2.0f;
			int x = tray.x() + 3 + Math.floorMod(i * 41 + 7, spread) + Math.round(sway);
			int y = tray.bottom() - 2 - Math.round(phase * travel);
			float alpha = Mth.sin(phase * Mth.PI) * 0.8f;
			graphics.fill(x, y, x + 1, y + 1, ARGB.color(alpha, i % 2 == 0 ? theme.accent() : theme.moteAlt()));
		}
	}
}
