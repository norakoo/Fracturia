package com.norako.fracturia.dimension.sift.entity.humbler_grub;

/** Ce que fait un Humbler Grub en dehors de se déplacer. Les durées sont celles des animations, en ticks. */
public enum HumblerGrubAction {
	NONE(0),
	/** L'acide remonte de sa queue à sa bouche, puis il crache. */
	SPIT(32),
	/** Un coup reçu avant le tir a annulé son crachat. */
	STUN(40);

	private final int ticks;

	HumblerGrubAction(int ticks) {
		this.ticks = ticks;
	}

	public int ticks() {
		return ticks;
	}
}
