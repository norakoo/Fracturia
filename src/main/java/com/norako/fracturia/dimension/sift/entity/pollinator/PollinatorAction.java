package com.norako.fracturia.dimension.sift.entity.pollinator;

/** Ce que fait un Pollinator en dehors de se déplacer. Les durées sont celles des animations, en ticks. */
public enum PollinatorAction {
	NONE(0),
	/** Le coup de langue. */
	STRIKE(22),
	/** Son ventre se remplit, puis il crache un globe de graines. */
	SPIT(36),
	/** Sa langue a été bloquée par un bouclier. */
	STUN(40);

	private final int ticks;

	PollinatorAction(int ticks) {
		this.ticks = ticks;
	}

	public int ticks() {
		return ticks;
	}
}
