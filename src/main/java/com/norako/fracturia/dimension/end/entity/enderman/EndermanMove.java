package com.norako.fracturia.dimension.end.entity.enderman;

/** Ce que fait un Enderman, en dehors de rester là et de marcher. Durées en ticks. */
public enum EndermanMove {
	/** On l'a regardé : il se fige, ouvre les bras et hurle. */
	RAGE(76, 62),
	CLAW_RIGHT(20, 0),
	CLAW_LEFT(20, 0),
	/** Il se téléporte en face d'un bloc, se baisse, l'arrache du sol et le contemple. */
	GRAB(59, 47),
	/** Il se baisse, pose son bloc au sol et le regarde. */
	PLACE(58, 46);

	private final int duration;
	private final int helpless;

	EndermanMove(int duration, int helpless) {
		this.duration = duration;
		this.helpless = helpless;
	}

	public int duration() {
		return duration;
	}

	/** Pendant combien de temps il ne peut rien faire d'autre. */
	public int helpless() {
		return helpless;
	}

	public boolean isClaw() {
		return this == CLAW_RIGHT || this == CLAW_LEFT;
	}
}
