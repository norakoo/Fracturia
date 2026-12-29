package com.norako.fracturia.dimension.sift.entity.echo_golem;

/** Ce que fait un Echo Golem sauvage en dehors de marcher. Les durées sont celles des animations, en ticks. */
public enum EchoGolemAction {
	NONE(0),
	SIT_DOWN(26),
	/** Assis, il somnole tant qu'il en a envie. */
	SIT(0),
	GET_UP(24),
	DANCE(160),
	/** Son cube s'éteint, il se cache, puis plonge dans le sol. */
	DIVE(48),
	/** Caché sous terre : on ne peut ni le voir ni le toucher. */
	UNDERGROUND(0),
	APPEAR(40),
	/** Un Singer le crée : son cube se forme en l'air, puis il sort de terre dessous. */
	BORN(104);

	private final int ticks;

	EchoGolemAction(int ticks) {
		this.ticks = ticks;
	}

	/** Zéro : l'action dure jusqu'à ce qu'on l'arrête. */
	public int ticks() {
		return ticks;
	}

	/** Il ne protège personne et ne répond plus à la corne. */
	public boolean isHiding() {
		return this == DIVE || this == UNDERGROUND || this == BORN;
	}
}
