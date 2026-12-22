package com.norako.fracturia.client.screen.container;

import com.norako.fracturia.client.ui.UiRect;
import com.norako.fracturia.client.ui.UiSprites;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

/**
 * Remplace, au moment de les dessiner, les petits sprites beiges des stations de Minecraft
 * (boutons d'enchantement, cases de recettes et de motifs, poignées d'ascenseur, boutons de la
 * balise, croix d'erreur, cases bloquées du crafter) par leur version Fracturia, dessinée sans
 * image. Tout sprite inconnu est dessiné normalement.
 */
public final class StationSprites {
	private static final int CELL = 0xFF120B22;
	private static final int CELL_SELECTED = 0xFF2A1E48;
	private static final int SHADOW = 0xFF04030A;
	private static final int RIM = 0xFF3A2C66;
	private static final int GOLD = 0xFFF3D68A;
	private static final int GOLD_DARK = 0xFFC9A24A;
	private static final int OUTLINE = 0xFF140C24;

	private StationSprites() {
	}

	/** À appeler à la place de {@code graphics.blitSprite(pipeline, sprite, x, y, width, height)}. */
	public static void blit(GuiGraphicsExtractor graphics, Identifier sprite, int x, int y, int width, int height) {
		if (!Identifier.DEFAULT_NAMESPACE.equals(sprite.getNamespace())) {
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, width, height);
			return;
		}
		switch (sprite.getPath()) {
			case "container/enchanting_table/enchantment_slot" -> UiSprites.draw(graphics, UiSprites.BUTTON, new UiRect(x, y, width, height));
			case "container/enchanting_table/enchantment_slot_highlighted" ->
				UiSprites.draw(graphics, UiSprites.BUTTON_HOVERED, new UiRect(x, y, width, height));
			case "container/enchanting_table/enchantment_slot_disabled", "container/beacon/button_disabled" -> disabled(graphics, x, y, width, height);
			case "container/stonecutter/recipe", "container/loom/pattern", "container/beacon/button" -> cell(graphics, x, y, width, height, false);
			case "container/stonecutter/recipe_highlighted", "container/loom/pattern_highlighted", "container/beacon/button_highlighted" ->
				cell(graphics, x, y, width, height, true);
			case "container/stonecutter/recipe_selected", "container/loom/pattern_selected", "container/beacon/button_selected" ->
				selected(graphics, x, y, width, height);
			case "container/stonecutter/scroller", "container/loom/scroller" -> handle(graphics, x, y, width, height, true);
			case "container/stonecutter/scroller_disabled", "container/loom/scroller_disabled" -> handle(graphics, x, y, width, height, false);
			case "container/loom/error", "container/cartography_table/error" -> StationStyle.errorAt(graphics, x + width / 2, y + height / 2);
			case "container/crafter/disabled_slot" -> lockedSlot(graphics, x, y, width, height);
			default -> graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, width, height);
		}
	}

	/** Case sombre creusée ; au survol, reflet et liseré dorés. */
	private static void cell(GuiGraphicsExtractor graphics, int x, int y, int width, int height, boolean hovered) {
		graphics.fill(x, y, x + width, y + height, CELL);
		graphics.fill(x, y, x + width, y + 1, SHADOW);
		graphics.fill(x, y, x + 1, y + height, SHADOW);
		int rim = hovered ? GOLD : RIM;
		graphics.fill(x + 1, y + height - 1, x + width, y + height, rim);
		graphics.fill(x + width - 1, y + 1, x + width, y + height - 1, rim);
		if (hovered) {
			graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, ARGB.color(0.16f, 0xF3D68A));
			graphics.fill(x, y, x + width, y + 1, GOLD);
			graphics.fill(x, y, x + 1, y + height, GOLD);
		}
	}

	/** Case choisie : fond violet et cadre doré complet. */
	private static void selected(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
		graphics.fill(x, y, x + width, y + height, GOLD);
		graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, CELL_SELECTED);
	}

	/** Bouton ou case impossible à utiliser : à peine visible. */
	private static void disabled(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
		graphics.fill(x, y, x + width, y + height, 0xC00C0718);
		graphics.fill(x + 1, y + height - 1, x + width, y + height, 0x803A2C66);
		graphics.fill(x + width - 1, y + 1, x + width, y + height - 1, 0x803A2C66);
	}

	/** Poignée d'ascenseur : dorée, ou violet éteint quand on ne peut pas défiler. */
	private static void handle(GuiGraphicsExtractor graphics, int x, int y, int width, int height, boolean active) {
		graphics.fill(x, y, x + width, y + height, OUTLINE);
		graphics.fillGradient(x + 1, y + 1, x + width - 1, y + height - 1, active ? GOLD : 0xFF4A3C78, active ? GOLD_DARK : 0xFF2A1E48);
		int grip = active ? 0xFF8A6A2E : 0xFF1A1030;
		int cy = y + height / 2;
		for (int i = -2; i <= 2; i += 2) {
			graphics.fill(x + 3, cy + i, x + width - 3, cy + i + 1, grip);
		}
	}

	/** Case du crafter bloquée : case sombre barrée d'une croix éteinte. */
	private static void lockedSlot(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
		cell(graphics, x, y, width, height, false);
		int cx = x + width / 2;
		int cy = y + height / 2;
		for (int i = -4; i <= 4; i++) {
			graphics.fill(cx + i - 1, cy + i - 1, cx + i + 1, cy + i + 1, 0xFF5A2A40);
			graphics.fill(cx + i - 1, cy - i - 1, cx + i + 1, cy - i + 1, 0xFF5A2A40);
		}
	}
}
