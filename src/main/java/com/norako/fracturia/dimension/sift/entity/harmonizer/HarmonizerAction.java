package com.norako.fracturia.dimension.sift.entity.harmonizer;

/** Ce que fait un Harmonizer en dehors de se déplacer. Les durées sont celles des animations, en ticks. */
public enum HarmonizerAction {
	NONE(0),
	/** Il lève une tentacule et l'abat sur sa cible. */
	TENTACLE(48),
	/** Il se referme, puis s'ouvre d'un coup et lance ses faisceaux. */
	LINK_START(38),
	/** Grand ouvert, il nourrit ses liens. Ils continuent ensuite pendant qu'il se bat. */
	LINK(64),
	/** Un Sifter lié vient de mourir : il encaisse. */
	LINK_BREAK(36),
	/** Il rugit, et d'autres Sifters sortent du sol. */
	SUMMON(76),
	/** L'orbe attire les joueurs, puis il cogne le sol. */
	VORTEX(124),
	/** Un bouclier a arrêté sa tentacule. */
	STUN(40),
	DEATH(118);

	private final int ticks;

	HarmonizerAction(int ticks) {
		this.ticks = ticks;
	}

	public int ticks() {
		return ticks;
	}

	public boolean isLinking() {
		return this == LINK_START || this == LINK;
	}
}
