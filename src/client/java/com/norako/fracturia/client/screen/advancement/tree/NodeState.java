package com.norako.fracturia.client.screen.advancement.tree;

/**
 * État d'affichage d'un avancement dans l'arbre.
 */
public enum NodeState {
	/** Obtenu : cadre doré, léger halo, liens dorés. */
	OBTAINED("obtained"),
	/** Pas encore obtenu, mais son parent l'est (ou c'est la racine) : cadre argenté. */
	AVAILABLE("available"),
	/** Son parent n'est pas encore obtenu : cadre sombre, icône assombrie. */
	LOCKED("locked"),
	/** Avancement caché pas encore obtenu : icône et description masquées. */
	SECRET("secret");

	private final String spriteSuffix;

	NodeState(String spriteSuffix) {
		this.spriteSuffix = spriteSuffix;
	}

	public String spriteSuffix() {
		return spriteSuffix;
	}
}
