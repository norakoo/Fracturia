package com.norako.fracturia.dimension.sift.entity.hunter;

/** Ce que fait un Hunter en dehors de se déplacer. Les durées sont celles des animations, en ticks. */
public enum HunterAction {
	NONE(0),
	/** Il bondit et retombe griffes en avant. */
	POUNCE(31),
	/** Chain and Pull : il fait tournoyer sa chaîne, la lance, puis tire sa proie. Son bond suit, sans attendre la fin de l'animation. */
	LASSO(36),
	/** Soul Wave : il saute sur place, et son choc lance l'onde d'âmes. */
	SOUL_STOMP(33),
	/** Il a manqué son bond. */
	STUN(40);

	private final int ticks;

	HunterAction(int ticks) {
		this.ticks = ticks;
	}

	public int ticks() {
		return ticks;
	}
}
