package com.norako.fracturia.dimension.sift.entity.nester;

/** Ce que fait un Nester en dehors de se déplacer. Les durées sont celles des animations, en ticks. */
public enum NesterAction {
	NONE(0),
	/** La morsure, quand la cible est à portée de gueule. */
	BITE(22),
	/** Il se tasse, bondit gueule ouverte et la referme en retombant. */
	LUNGE(24),
	DODGE_LEFT(13),
	DODGE_RIGHT(13),
	/** Sa morsure a été bloquée par un bouclier. */
	STUN(40);

	private final int ticks;

	NesterAction(int ticks) {
		this.ticks = ticks;
	}

	public int ticks() {
		return ticks;
	}
}
