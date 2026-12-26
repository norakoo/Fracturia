package com.norako.fracturia.dimension.sift.entity.humbler_nymph;

/** Ce que fait un Humbler Nymph en dehors de se déplacer. Les durées sont celles des animations, en ticks. */
public enum HumblerNymphAction {
	NONE(0),
	/** Il prend son élan, puis fait trois tours sur lui-même, les lames tendues. */
	SPIN(34),
	/** Un bouclier a arrêté ses lames. */
	STUN(40);

	private final int ticks;

	HumblerNymphAction(int ticks) {
		this.ticks = ticks;
	}

	public int ticks() {
		return ticks;
	}
}
