package com.norako.fracturia.dimension.sift.entity.warden;

/** Le minutage de l'apparition des Wardens, en ticks, partagé par l'animation, le son et la secousse de l'écran. */
public final class WardenEmergence {
	public static final int DURATION = 144;
	/** Départ du son : le Warden se cambre, et le cri est au plus fort quand il se jette en avant. */
	public static final int ROAR_SOUND = 87;
	/** Le Warden se jette en avant, puis se calme. */
	public static final int ROAR_START = 92;
	public static final int ROAR_END = 128;

	private WardenEmergence() {
	}
}
