package com.norako.fracturia.dimension.sift.entity.humbler_imago;

/** Ce que fait un Humbler Imago en dehors de guetter et de tourner. Les durées sont celles des animations, en ticks. */
public enum HumblerImagoAction {
	NONE(0),
	/** Il se hisse hors du trou et rugit. */
	SPAWN(124),
	/** Il lève une patte et l'abat : une onde de feu part de l'impact. */
	LIMB_IMPACT(60),
	/** Il balance ses deux pattes de devant. */
	FLICK(60),
	/** Son dos relâche un nuage de spores, et des tourelles sortent de terre. */
	TOXIC_SPRAY(86),
	/** Il se traîne hors du trou et martèle le sol. */
	MYRIAD_STOMPS(104),
	/** Épuisé, il s'effondre. */
	STUN_FALL(20),
	STUN(58),
	STUN_RISE(22),
	/** Il recule, tombe dans son trou, et le trou se rebouche. */
	DEATH(124);

	private final int ticks;

	HumblerImagoAction(int ticks) {
		this.ticks = ticks;
	}

	public int ticks() {
		return ticks;
	}

	/** Ce qui vient tout de suite après. */
	HumblerImagoAction next() {
		return switch (this) {
			case MYRIAD_STOMPS -> STUN_FALL;
			case STUN_FALL -> STUN;
			case STUN -> STUN_RISE;
			default -> NONE;
		};
	}

	/** Vrai quand il ne peut plus se défendre. */
	boolean isHelpless() {
		return this == STUN_FALL || this == STUN;
	}
}
