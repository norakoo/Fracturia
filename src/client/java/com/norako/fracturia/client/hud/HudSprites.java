package com.norako.fracturia.client.hud;

import com.norako.fracturia.Fracturia;
import net.minecraft.resources.Identifier;

/** Sprites du HUD Fracturia ({@code textures/gui/sprites/hud/...}). */
public final class HudSprites {
	/** Cadre doré de la case choisie, avec sa petite gemme : 22 x 25 (gemme de 3 px au-dessus du cadre). */
	public static final Identifier HOTBAR_SELECTION = Fracturia.id("hud/hotbar_selection");
	public static final int SELECTION_WIDTH = 22;
	public static final int SELECTION_HEIGHT = 25;
	public static final int SELECTION_GEM = 3;

	private HudSprites() {
	}
}
