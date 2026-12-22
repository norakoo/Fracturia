package com.norako.fracturia.client.screen.advancement.info;

import com.norako.fracturia.client.screen.advancement.tree.NodeState;
import com.norako.fracturia.client.screen.advancement.tree.TreeNode;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * Textes affichés pour un avancement, en respectant les règles des avancements secrets :
 * tant qu'un avancement caché n'est pas obtenu, ni son nom ni sa description ne sont révélés.
 */
public final class AdvancementTexts {
	public static final int OBTAINED_COLOR = 0xFFF3D68A;
	public static final int AVAILABLE_COLOR = 0xFFD8D8E6;
	public static final int LOCKED_COLOR = 0xFF8A84A6;
	public static final int SECRET_COLOR = 0xFFB49CFF;
	public static final int TASK_COLOR = 0xFF9ADF8C;
	public static final int GOAL_COLOR = 0xFF7FC8F0;
	public static final int CHALLENGE_COLOR = 0xFFD59CFF;

	private static final Component SECRET_TITLE = Component.translatable("gui.fracturia.advancements.secret.title");
	private static final Component SECRET_DESCRIPTION = Component.translatable("gui.fracturia.advancements.secret.description");

	private AdvancementTexts() {
	}

	public static Component title(TreeNode node) {
		return node.state() == NodeState.SECRET ? SECRET_TITLE : node.display().title();
	}

	public static Component description(TreeNode node) {
		return node.state() == NodeState.SECRET ? SECRET_DESCRIPTION : node.display().description();
	}

	/** « Objectif · Accompli » : le type (avec sa couleur) et l'état. */
	public static Component typeAndState(TreeNode node) {
		MutableComponent line = Component.empty();
		if (node.state() != NodeState.SECRET) {
			line.append(typeName(node.display().type()).copy().withColor(typeColor(node.display().type())));
			line.append(Component.literal(" · ").withColor(LOCKED_COLOR));
		}
		line.append(stateName(node.state()).copy().withColor(stateColor(node.state())));
		return line;
	}

	/** « Progrès », « Objectif » ou « Défi ». */
	public static Component typeName(AdvancementType type) {
		return Component.translatable("gui.fracturia.advancements.type." + type.getSerializedName());
	}

	public static int typeColor(AdvancementType type) {
		return switch (type) {
			case TASK -> TASK_COLOR;
			case GOAL -> GOAL_COLOR;
			case CHALLENGE -> CHALLENGE_COLOR;
		};
	}

	public static Component stateName(NodeState state) {
		return Component.translatable("gui.fracturia.advancements.state." + state.spriteSuffix());
	}

	public static int stateColor(NodeState state) {
		return switch (state) {
			case OBTAINED -> OBTAINED_COLOR;
			case AVAILABLE -> AVAILABLE_COLOR;
			case LOCKED -> LOCKED_COLOR;
			case SECRET -> SECRET_COLOR;
		};
	}

	/**
	 * Progression lisible (« 3/5 »), seulement pour un avancement à plusieurs critères
	 * et pas encore obtenu ; sinon {@code null}. Rien n'est montré pour un avancement secret.
	 */
	public static Component progressText(TreeNode node) {
		if (node.progress() == null || node.state() == NodeState.OBTAINED || node.state() == NodeState.SECRET) {
			return null;
		}
		return node.progress().getProgressText();
	}

	/** Progression entre 0 et 1, à utiliser avec {@link #progressText(TreeNode)}. */
	public static float progressRatio(TreeNode node) {
		return node.progress() == null ? 0.0f : node.progress().getPercent();
	}
}
