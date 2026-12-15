package com.norako.fracturia.client.advancement.ui;

import net.minecraft.util.Util;

/**
 * Outils d'animation basés sur le temps réel écoulé, indépendants du nombre d'images par seconde.
 */
public final class UiAnimation {
	private UiAnimation() {
	}

	/** Rapproche {@code current} de {@code target} de façon amortie ; {@code speed} en 1/seconde. */
	public static float approach(float current, float target, float speed, float dt) {
		float t = 1.0f - (float) Math.exp(-speed * dt);
		return current + (target - current) * t;
	}

	/** Chronomètre d'images : renvoie le temps écoulé depuis l'appel précédent, en secondes (max 0,1 s). */
	public static final class FrameClock {
		private long last = -1L;

		public float tick() {
			long now = Util.getMillis();
			float dt = last < 0L ? 0.0f : (now - last) / 1000.0f;
			last = now;
			return Math.min(Math.max(dt, 0.0f), 0.1f);
		}
	}
}
