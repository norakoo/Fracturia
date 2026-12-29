package com.norako.fracturia.dimension.sift.entity.singer;

/** Ce que fait un Singer en dehors de marcher. Les durées sont celles des animations, en ticks. */
public enum SingerAction {
	NONE(0),
	SING(144),
	DANCE(128),
	/** Il chante pour créer un Echo Golem, puis danse avec lui. */
	CREATE(118);

	private final int ticks;

	SingerAction(int ticks) {
		this.ticks = ticks;
	}

	/** Zéro : l'action dure jusqu'à ce qu'on l'arrête. */
	public int ticks() {
		return ticks;
	}

	public boolean isSinging() {
		return this == SING || this == CREATE;
	}
}
