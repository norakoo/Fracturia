package com.norako.fracturia.client.screen.creative;

import com.norako.fracturia.client.screen.inventory.InventorySprites;
import com.norako.fracturia.client.screen.inventory.PlayerPedestal;
import com.norako.fracturia.client.ui.UiRect;
import com.norako.fracturia.client.ui.UiSprites;
import com.norako.fracturia.client.ui.widget.WidgetStyle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.ARGB;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import org.jspecify.annotations.Nullable;

/**
 * Habillage Fracturia du mode créatif : même panneau et mêmes cases que l'inventaire de survie,
 * champ de recherche et ascenseur aux couleurs de Fracturia, personnage sur un petit socle dans
 * l'onglet Inventaire. Les onglets sont dessinés par {@link CreativeTabStyle}. Le fonctionnement
 * (onglets, recherche, défilement, pages de Fabric) reste celui de Minecraft.
 */
public final class CreativeStyle {
	/** Couleur du titre de l'onglet (doré, comme les titres des menus). */
	public static final int LABEL_COLOR = 0xFFF3D68A;
	/** Champ de recherche : position du fond dessiné par Minecraft dans sa texture. */
	private static final UiRect SEARCH_FIELD = new UiRect(80, 4, 90, 12);
	/** Fenêtre du personnage dans l'onglet Inventaire. */
	private static final UiRect PLAYER_WINDOW = new UiRect(73, 6, 32, 43);
	/** Rail de l'ascenseur. */
	private static final int SCROLL_X = 175;
	private static final int SCROLL_Y = 18;
	private static final int SCROLL_HEIGHT = 112;
	private static final int SCROLLER_WIDTH = 12;
	private static final int SCROLLER_HEIGHT = 15;
	private static final int TRACK_BACK = 0xEE0A0716;
	private static final int TRACK_DARK = 0xFF04030A;
	private static final int TRACK_LIGHT = 0xFF423470;
	private static final int HANDLE_BORDER = 0xFF1A1030;
	private static final int HANDLE_COLOR = 0xFFB79CFF;
	private static final int HANDLE_SHINE = 0xFFDCCBFF;
	private static final int HANDLE_ACTIVE = 0xFFF3D68A;
	private static final int HANDLE_DISABLED = 0xFF4A3A78;

	private CreativeStyle() {
	}

	/**
	 * Le fond du panneau, à la place de la texture de l'onglet : panneau, cases, champ de recherche
	 * (onglet Recherche) et socle du personnage (onglet Inventaire).
	 */
	public static void extractPanel(GuiGraphicsExtractor graphics, AbstractContainerMenu menu, CreativeModeTab tab, @Nullable Slot destroySlot,
		boolean searchFocused, int left, int top, int imageWidth, int imageHeight) {
		UiSprites.draw(graphics, UiSprites.PANEL, new UiRect(left, top, imageWidth, imageHeight));
		for (int i = 0; i < menu.slots.size(); i++) {
			Slot slot = menu.slots.get(i);
			if (slot.isActive()) {
				graphics.blitSprite(RenderPipelines.GUI_TEXTURED, InventorySprites.SLOT, left + slot.x - 1, top + slot.y - 1, 18, 18);
			}
		}
		if (tab.getType() == CreativeModeTab.Type.INVENTORY) {
			if (destroySlot != null) {
				graphics.blitSprite(RenderPipelines.GUI_TEXTURED, InventorySprites.SLOT_DESTROY, left + destroySlot.x - 1, top + destroySlot.y - 1, 18, 18);
			}
			UiRect window = PLAYER_WINDOW;
			PlayerPedestal.extract(graphics, new UiRect(left + window.x(), top + window.y(), window.width(), window.height()), PlayerPedestal.SMALL);
		} else if (tab.getType() == CreativeModeTab.Type.SEARCH) {
			WidgetStyle.field(graphics, left + SEARCH_FIELD.x(), top + SEARCH_FIELD.y(), SEARCH_FIELD.width(), SEARCH_FIELD.height(), searchFocused, true);
		}
		if (tab.canScroll()) {
			int x = left + SCROLL_X - 1;
			int y = top + SCROLL_Y - 1;
			int x1 = x + SCROLLER_WIDTH + 2;
			int y1 = y + SCROLL_HEIGHT + 2;
			graphics.fill(x, y, x1, y1, TRACK_BACK);
			graphics.fill(x, y, x1, y + 1, TRACK_DARK);
			graphics.fill(x, y, x + 1, y1, TRACK_DARK);
			graphics.fill(x + 1, y1 - 1, x1, y1, TRACK_LIGHT);
			graphics.fill(x1 - 1, y + 1, x1, y1, TRACK_LIGHT);
		}
	}

	/**
	 * La poignée de l'ascenseur, à la place du sprite de Minecraft : lilas, dorée pendant qu'on la
	 * tire, éteinte s'il n'y a rien à faire défiler.
	 */
	public static void extractScroller(GuiGraphicsExtractor graphics, int x, int y, boolean enabled, boolean grabbed) {
		int color = !enabled ? HANDLE_DISABLED : grabbed ? HANDLE_ACTIVE : HANDLE_COLOR;
		graphics.fill(x, y, x + SCROLLER_WIDTH, y + SCROLLER_HEIGHT, HANDLE_BORDER);
		graphics.fill(x + 1, y + 1, x + SCROLLER_WIDTH - 1, y + SCROLLER_HEIGHT - 1, color);
		if (enabled) {
			graphics.fill(x + 1, y + 1, x + SCROLLER_WIDTH - 1, y + 2, grabbed ? 0xFFFFF0C8 : HANDLE_SHINE);
			int lineColor = ARGB.multiplyAlpha(HANDLE_BORDER, 0.55f);
			for (int i = 0; i < 3; i++) {
				int lineY = y + 5 + i * 2;
				graphics.fill(x + 3, lineY, x + SCROLLER_WIDTH - 3, lineY + 1, lineColor);
			}
		}
	}

	/** Bouton de page de Fabric (◀ ou ▶) : petit bouton sombre, flèche lilas, dorée au survol. */
	public static void extractPageButton(GuiGraphicsExtractor graphics, int x, int y, int width, int height, boolean next, boolean hovered,
		boolean active) {
		float alpha = active ? 1.0f : 0.45f;
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, UiSprites.BUTTON, x, y, width, height, alpha);
		if (hovered) {
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, UiSprites.BUTTON_HOVERED, x, y, width, height);
		}
		int color = ARGB.multiplyAlpha(hovered ? HANDLE_ACTIVE : HANDLE_COLOR, alpha);
		int centerY = y + height / 2;
		int tipX = next ? x + width / 2 + 1 : x + width / 2 - 2;
		for (int i = 0; i < 3; i++) {
			int columnX = next ? tipX - i : tipX + i;
			graphics.fill(columnX, centerY - i - 1, columnX + 1, centerY + i, color);
		}
	}
}
