package com.norako.fracturia.dimension.sift.entity.humbler_mite;

/** Ce que fait un Humbler Mite en dehors de se déplacer. Les durées sont celles des animations, en ticks. */
public enum HumblerMiteAction {
	NONE(0),
	/** Il se plante, gonfle, puis explose. */
	SWELL(24),
	/** Un coup reçu pendant qu'il gonflait a annulé son explosion. */
	STUN(40),
	/** Il bascule sur le côté, enfle par à-coups, puis explose. */
	DEATH(22);

	private final int ticks;

	HumblerMiteAction(int ticks) {
		this.ticks = ticks;
	}

	public int ticks() {
		return ticks;
	}
}
