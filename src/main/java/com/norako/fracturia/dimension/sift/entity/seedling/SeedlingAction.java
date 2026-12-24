package com.norako.fracturia.dimension.sift.entity.seedling;

/** Ce que fait un Seedling en dehors de se déplacer. Les durées sont celles des animations, en ticks. */
public enum SeedlingAction {
	NONE(0, false),
	/** Assis, tant que personne ne le dérange. */
	SIT(0, false),
	/** Un petit bond pour avancer. Tant qu'il se promène, ils s'enchaînent sans pause. */
	HOP(10, false),
	BITE(26, true),
	/** Sa morsure a été bloquée par un bouclier. */
	STUN(40, true),
	/** Un projectile arrive : il ouvre la gueule. */
	OPEN_MOUTH(9, true),
	/** Il referme la gueule dessus, mâche et avale. */
	SWALLOW(26, true);

	private final int ticks;
	private final boolean planted;

	SeedlingAction(int ticks, boolean planted) {
		this.ticks = ticks;
		this.planted = planted;
	}

	/** Zéro : l'action dure jusqu'à ce qu'on l'arrête. */
	public int ticks() {
		return ticks;
	}

	/** Il ne se déplace pas et ne se retourne pas pendant cette action. */
	public boolean isPlanted() {
		return planted;
	}
}
