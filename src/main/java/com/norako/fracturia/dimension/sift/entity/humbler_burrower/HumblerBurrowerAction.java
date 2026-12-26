package com.norako.fracturia.dimension.sift.entity.humbler_burrower;

/** Ce que fait un Humbler Burrower en dehors de marcher. Les durées sont celles des animations, en ticks. */
public enum HumblerBurrowerAction {
	NONE(0),
	/** Il apparaît : sa nageoire se dresse, replonge, puis il jaillit et rugit. */
	SPAWN(77),
	/** Il plonge dans la terre. */
	DIG(44),
	/** Il nage sous la terre, aussi longtemps qu'il veut : seule sa nageoire dépasse. */
	BURIED(Integer.MAX_VALUE),
	/** La terre tremble, puis il jaillit. */
	EMERGE(55),
	/** Il lance trois mottes de poison. */
	POISON(40),
	/** Il projette des Mites en l'air. */
	SUMMON(60),
	/** Son épine a cédé : il est arraché du sol. */
	DUG_UP(24),
	STUN(100),
	DEATH(72);

	private final int ticks;

	HumblerBurrowerAction(int ticks) {
		this.ticks = ticks;
	}

	public int ticks() {
		return ticks;
	}

	/** Ce qui vient tout de suite après. */
	HumblerBurrowerAction next() {
		return switch (this) {
			case DIG -> BURIED;
			case DUG_UP -> STUN;
			// Dès qu'il se remet, il retourne sous terre faire repousser son épine
			case STUN -> DIG;
			default -> NONE;
		};
	}
}
