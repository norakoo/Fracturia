package com.norako.fracturia.client.screen.inventory;

import com.norako.fracturia.Fracturia;
import net.minecraft.resources.Identifier;

/** Sprites de l'inventaire Fracturia ({@code textures/gui/sprites/inventory/...}). */
public final class InventorySprites {
	/** Case sombre creusée, 18 x 18 (la case de 16 px et son bord). */
	public static final Identifier SLOT = Fracturia.id("inventory/slot");
	/** Case du résultat d'artisanat, bord doré, 18 x 18. */
	public static final Identifier SLOT_RESULT = Fracturia.id("inventory/slot_result");
	/** Liseré doré du survol, 20 x 20 (déborde d'un pixel autour de la case). */
	public static final Identifier SLOT_HIGHLIGHT = Fracturia.id("inventory/slot_highlight");
	/** Flèche entre la grille d'artisanat et le résultat, 16 x 13. */
	public static final Identifier CRAFT_ARROW = Fracturia.id("inventory/craft_arrow");
	/** Socle éclairé sous le personnage, 48 x 14. */
	public static final Identifier PEDESTAL = Fracturia.id("inventory/pedestal");

	/** Petit socle de l'onglet Inventaire du mode créatif, 32 x 10. */
	public static final Identifier PEDESTAL_SMALL = Fracturia.id("inventory/pedestal_small");
	/** Case de destruction du mode créatif (croix rouge), 18 x 18. */
	public static final Identifier SLOT_DESTROY = Fracturia.id("inventory/slot_destroy");

	private InventorySprites() {
	}
}
