package com.norako.fracturia.client.screen.advancement.ui;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.client.screen.advancement.tree.NodeState;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.resources.Identifier;

/**
 * Sprites propres au menu des avancements (onglets, cadres des avancements, sélection, halo).
 * Les sprites communs à tous les écrans sont dans {@code client.ui.UiSprites}.
 *
 * <p>Ce sont des sprites de l'atlas GUI ({@code textures/gui/sprites/advancements/...}) : leur
 * fichier {@code .mcmeta} indique le découpage en neuf parties (nine-slice). Un cadre garde donc
 * des bordures nettes quelle que soit sa taille, sans jamais étirer les coins.
 */
public final class AdvancementSprites {
	public static final Identifier TAB = sprite("tab");
	public static final Identifier TAB_HOVERED = sprite("tab_hovered");
	public static final Identifier TAB_SELECTED = sprite("tab_selected");
	/** Coins dorés autour de l'avancement sélectionné (30 x 30). */
	public static final Identifier NODE_SELECTION = sprite("node/node_selection");
	public static final int NODE_SELECTION_SIZE = 30;
	/** Losange doré à droite de l'onglet sélectionné (sprite simple, non extensible). */
	public static final Identifier TAB_MARKER = sprite("tab_marker");
	public static final int TAB_MARKER_SIZE = 7;
	/** Halo doré derrière un avancement obtenu (40 x 40). */
	public static final Identifier NODE_GLOW = sprite("node/node_glow");

	/** Cadres d'avancement : un par type (task, goal, challenge) et par état. */
	private static final Map<AdvancementType, Map<NodeState, Identifier>> NODE_FRAMES = new EnumMap<>(AdvancementType.class);

	static {
		for (AdvancementType type : AdvancementType.values()) {
			Map<NodeState, Identifier> byState = new EnumMap<>(NodeState.class);
			for (NodeState state : NodeState.values()) {
				byState.put(state, sprite("node/" + type.getSerializedName() + "_" + state.spriteSuffix()));
			}
			NODE_FRAMES.put(type, byState);
		}
	}

	private AdvancementSprites() {
	}

	public static Identifier nodeFrame(AdvancementType type, NodeState state) {
		return NODE_FRAMES.get(type).get(state);
	}

	private static Identifier sprite(String name) {
		return Fracturia.id("advancements/" + name);
	}
}
