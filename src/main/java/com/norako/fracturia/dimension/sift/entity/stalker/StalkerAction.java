package com.norako.fracturia.dimension.sift.entity.stalker;

/** Ce que fait un Stalker en dehors de se déplacer. Les durées sont celles des animations, en ticks. */
public enum StalkerAction {
	NONE(0),
	/** Attack Combo : un coup de chaque griffe, deux tours sur place, puis il se jette en avant. */
	COMBO(51),
	/** Dash : bras en arrière, puis il fonce tout droit en laissant des images spectrales. */
	DASH(31),
	/** Un bouclier ou un mur a arrêté sa course. */
	STUN(40);

	private final int ticks;

	StalkerAction(int ticks) {
		this.ticks = ticks;
	}

	public int ticks() {
		return ticks;
	}
}
