package com.norako.fracturia.dimension.sift.entity.trapper;

/** Ce que fait un Trapper en dehors de se déplacer. Les durées sont celles des animations, en ticks. */
public enum TrapperAction {
	NONE(0),
	/** Pillar Summon : il lève ses griffes, les abat, et huit piliers sortent autour de sa cible. */
	SNARE_ATTACK(34),
	/** Deux coups de griffes, puis il file en arrière. */
	SWIPE_ESCAPE(35),
	/** Un bouclier a arrêté ses griffes. */
	STUN(40);

	private final int ticks;

	TrapperAction(int ticks) {
		this.ticks = ticks;
	}

	public int ticks() {
		return ticks;
	}
}
