package com.norako.fracturia.dimension.sift.entity.scavenger;

/** Ce que fait un Scavenger en dehors de se déplacer. Les durées sont celles des animations, en ticks. */
public enum ScavengerAction {
	NONE(0),
	/** Ses mains s'allument, puis chacune lance un projectile d'âme. */
	CAST(42),
	/** Dodge : il file en arrière. */
	DODGE(20),
	/** On l'a frappé pendant que ses mains s'allumaient. */
	STUN(40);

	private final int ticks;

	ScavengerAction(int ticks) {
		this.ticks = ticks;
	}

	public int ticks() {
		return ticks;
	}
}
