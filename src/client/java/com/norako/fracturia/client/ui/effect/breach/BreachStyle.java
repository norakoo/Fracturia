package com.norako.fracturia.client.ui.effect.breach;

/**
 * Réglages d'une ouverture {@link StyledBreach} : bords, lueur, intérieur, particules, pointes
 * (cristaux, glaçons, flammes...) et vagues. Chaque réglage a une valeur par défaut ; on ne
 * précise que ce qui change.
 */
public final class BreachStyle {
	/** Mouvement des particules dans l'ouverture. */
	public enum Particles { NONE, RISE, FALL, TWINKLE }

	float roughness = 0.14f;
	int glow = 0xFFFFFF;
	float glowAlpha = 0.3f;
	float glowMax = 20.0f;
	/** Battement de la lueur (0 = fixe, 1 = forte). */
	float pulse;
	/** Bandes du bord, de l'extérieur vers l'intérieur (1 pixel chacune). */
	int[] rim = {0x000000, 0xFFFFFF};
	int voidColor = 0x000000;
	int voidCenter = 0x101010;
	Particles particles = Particles.NONE;
	int[] particleColors = {0xFFFFFF};
	float particleChance = 0.12f;
	float particleSpeed = 0.2f;
	/** Vagues animées sur les bords (eau), en pixels. */
	float wave;
	/** Pointes qui sortent du bord : couleur à la base, au bout, chance par colonne, hauteur max. */
	int spikeBase;
	int spikeTip;
	float spikeChance;
	float spikeMax;
	/** Pointes qui vacillent (flammes, rayons). */
	boolean spikeFlicker;
	/** Pointes seulement au-dessus de l'ouverture (rayons, flammes qui montent). */
	boolean spikeUpOnly;

	public BreachStyle roughness(float value) {
		roughness = value;
		return this;
	}

	public BreachStyle glow(int color, float alpha, float max) {
		glow = color;
		glowAlpha = alpha;
		glowMax = max;
		return this;
	}

	public BreachStyle pulse(float value) {
		pulse = value;
		return this;
	}

	public BreachStyle rim(int... colors) {
		rim = colors;
		return this;
	}

	public BreachStyle inside(int border, int center) {
		voidColor = border;
		voidCenter = center;
		return this;
	}

	public BreachStyle particles(Particles mode, float chance, float speed, int... colors) {
		particles = mode;
		particleChance = chance;
		particleSpeed = speed;
		particleColors = colors;
		return this;
	}

	public BreachStyle wave(float pixels) {
		wave = pixels;
		return this;
	}

	public BreachStyle spikes(int base, int tip, float chance, float max, boolean flicker, boolean upOnly) {
		spikeBase = base;
		spikeTip = tip;
		spikeChance = chance;
		spikeMax = max;
		spikeFlicker = flicker;
		spikeUpOnly = upOnly;
		return this;
	}
}
