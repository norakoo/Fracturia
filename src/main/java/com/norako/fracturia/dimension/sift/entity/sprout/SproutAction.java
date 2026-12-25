package com.norako.fracturia.dimension.sift.entity.sprout;

/** Ce que fait un Sprout en dehors de se déplacer. Les durées sont celles des animations, en ticks. */
public enum SproutAction {
	NONE(0),
	/** Il bascule tête en bas, plonge et fouette avec ses tentacules. */
	WHIP(46),
	/** Il rétracte ses tentacules, puis tire le faisceau. */
	LINK_START(30),
	/** Le lien de vie, au plus long. */
	LINK(200),
	/** Le faisceau casse et ses tentacules ressortent. */
	LINK_END(26),
	/** Un autre Sprout vient de mourir près de lui. */
	ENRAGE(36),
	/** Un bouclier a arrêté son coup. */
	STUN(40);

	private final int ticks;

	SproutAction(int ticks) {
		this.ticks = ticks;
	}

	public int ticks() {
		return ticks;
	}

	public boolean isLinking() {
		return this == LINK_START || this == LINK;
	}
}
