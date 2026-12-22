package com.norako.fracturia.client.ui.effect.dimension;

/**
 * Réglages d'un {@link StyledEffect} : la traversée (fond, particules qui dérivent, étoiles qui
 * filent, ondes) et le flash de réapparition (voile, gerbe, particules qui tombent).
 */
public final class EffectStyle {
	int tintTop;
	int tintBottom;
	int passageTop;
	int passageBottom;
	int[] driftColors;
	int driftCount = 140;
	float driftVelocity = -0.2f;
	int driftSize = 2;
	int[] stars;
	float starsRate = 1.0f;
	int ringColor = -1;
	int flashColor = 0xFFFFFF;
	int flashCore = 0xFFFFFF;
	float flashStrength = 1.0f;
	int[] burstColors;
	int[] fallColors;
	float fallVelocity = 0.15f;

	/** Teinte du monde derrière l'écran de mort. */
	public EffectStyle tint(int top, int bottom) {
		tintTop = top;
		tintBottom = bottom;
		return this;
	}

	/** Fond de la traversée, du haut vers le bas. */
	public EffectStyle passage(int top, int bottom) {
		passageTop = top;
		passageBottom = bottom;
		return this;
	}

	/** Particules qui dérivent pendant la traversée (vitesse négative = vers le haut). */
	public EffectStyle drift(int count, float velocity, int size, int... colors) {
		driftCount = count;
		driftVelocity = velocity;
		driftSize = size;
		driftColors = colors;
		return this;
	}

	/** Étoiles qui filent vers le joueur pendant la traversée. */
	public EffectStyle stars(float rate, int... colors) {
		starsRate = rate;
		stars = colors;
		return this;
	}

	/** Ondes qui s'élargissent depuis le centre pendant la traversée. */
	public EffectStyle rings(int color) {
		ringColor = color;
		return this;
	}

	public EffectStyle flash(int color, int core, float strength) {
		flashColor = color;
		flashCore = core;
		flashStrength = strength;
		return this;
	}

	/** Gerbe de particules au flash. */
	public EffectStyle burst(int... colors) {
		burstColors = colors;
		return this;
	}

	/** Particules qui tombent (ou montent) pendant le flash. */
	public EffectStyle fall(float velocity, int... colors) {
		fallVelocity = velocity;
		fallColors = colors;
		return this;
	}
}
