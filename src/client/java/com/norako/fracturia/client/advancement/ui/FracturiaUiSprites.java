package com.norako.fracturia.client.advancement.ui;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.client.advancement.tree.NodeState;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * Sprites d'interface du menu des avancements.
 *
 * <p>Ce sont des sprites de l'atlas GUI ({@code textures/gui/sprites/advancements/...}) : leur
 * fichier {@code .mcmeta} indique le découpage en neuf parties (nine-slice). Un cadre garde donc
 * des bordures nettes quelle que soit sa taille, sans jamais étirer les coins.
 */
public final class FracturiaUiSprites {
	public static final Identifier PANEL = sprite("panel");
	public static final Identifier BUTTON = sprite("button");
	public static final Identifier BUTTON_HOVERED = sprite("button_hovered");
	public static final Identifier TAB = sprite("tab");
	public static final Identifier TAB_HOVERED = sprite("tab_hovered");
	public static final Identifier TAB_SELECTED = sprite("tab_selected");
	/** Fond de l'infobulle d'un avancement (extensible). */
	public static final Identifier TOOLTIP = sprite("tooltip");
	/** Coins dorés autour de l'avancement sélectionné (30 x 30). */
	public static final Identifier NODE_SELECTION = sprite("node/node_selection");
	public static final int NODE_SELECTION_SIZE = 30;
	/** Barre de progression : fond, remplissage, remplissage à 100 % (extensibles, 5 px de haut). */
	public static final Identifier PROGRESS_BACK = sprite("progress_back");
	public static final Identifier PROGRESS_FILL = sprite("progress_fill");
	public static final Identifier PROGRESS_FILL_COMPLETE = sprite("progress_fill_complete");
	public static final int PROGRESS_HEIGHT = 5;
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

	private FracturiaUiSprites() {
	}

	public static Identifier nodeFrame(AdvancementType type, NodeState state) {
		return NODE_FRAMES.get(type).get(state);
	}

	private static Identifier sprite(String name) {
		return Fracturia.id("advancements/" + name);
	}

	/** Dessine un cadre extensible sur tout le rectangle. */
	public static void draw(GuiGraphicsExtractor graphics, Identifier sprite, UiRect rect) {
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, rect.x(), rect.y(), rect.width(), rect.height());
	}
}
