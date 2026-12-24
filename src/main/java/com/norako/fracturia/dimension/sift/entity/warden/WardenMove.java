package com.norako.fracturia.dimension.sift.entity.warden;

/** Ce qu'un Warden peut faire en combat. Les durées sont celles des animations, en ticks. */
public enum WardenMove {
	STRIKE_RIGHT(18, Footing.FREE),
	STRIKE_LEFT(18, Footing.FREE),
	SWEEP(32, Footing.PLANTED),
	SLAM(44, Footing.PLANTED),
	SCREAM(56, Footing.PLANTED),
	SONIC_BOOM(60, Footing.PLANTED),
	STUN(126, Footing.HELPLESS),
	BURROW(100, Footing.HELPLESS),
	SURFACE(48, Footing.HELPLESS);

	private final int ticks;
	private final Footing footing;

	WardenMove(int ticks, Footing footing) {
		this.ticks = ticks;
		this.footing = footing;
	}

	public int ticks() {
		return ticks;
	}

	public float seconds() {
		return ticks / 20.0F;
	}

	/** Il ne poursuit pas sa cible pendant ce mouvement. */
	public boolean isPlanted() {
		return footing != Footing.FREE;
	}

	/** Il ne pense plus : ni cible, ni déplacement, ni attaque. */
	public boolean isHelpless() {
		return footing == Footing.HELPLESS;
	}

	private enum Footing {
		FREE, PLANTED, HELPLESS
	}
}
