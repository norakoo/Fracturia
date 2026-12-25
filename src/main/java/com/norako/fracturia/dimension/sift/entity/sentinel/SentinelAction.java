package com.norako.fracturia.dimension.sift.entity.sentinel;

/** Ce que fait un Sentinel en dehors de se déplacer. Les durées sont celles des animations, en ticks. */
public enum SentinelAction {
	NONE(0),
	/** Tête baissée, il marche tout droit en la secouant et lâche ses darts. */
	BARRAGE(60),
	/** Un bouclier a arrêté trop de ses darts. */
	STUN(40);

	private final int ticks;

	SentinelAction(int ticks) {
		this.ticks = ticks;
	}

	public int ticks() {
		return ticks;
	}
}
