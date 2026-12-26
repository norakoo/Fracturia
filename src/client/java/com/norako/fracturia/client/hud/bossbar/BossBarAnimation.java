package com.norako.fracturia.client.hud.bossbar;

import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * État animé d'une barre de boss HD, côté client.
 *
 * <ul>
 *   <li>{@code shown} : la vie affichée, qui rejoint la vraie vie en douceur ;</li>
 *   <li>{@code trail} : les dégâts différés, qui restent un instant puis se résorbent ;</li>
 *   <li>{@code gauge} : la petite jauge, qui rejoint sa vraie valeur en douceur ;</li>
 *   <li>{@code appear} : l'opacité de la barre, pour l'apparition et la disparition.</li>
 * </ul>
 */
public final class BossBarAnimation {
	private static final float SMOOTHING = 10.0f;
	private static final float TRAIL_HOLD_SECONDS = 0.6f;
	private static final float TRAIL_SPEED = 0.8f;
	private static final float FADE_SPEED = 4.0f;
	private static final float GAUGE_FLASH_SPEED = 3.5f;

	private final HdBossBarStyle style;
	private Component name;
	private float shown;
	private float trail;
	private float trailHold;
	private float gauge = 1.0f;
	private float gaugeFlash;
	private float appear;
	private boolean removing;
	private float time;

	public BossBarAnimation(HdBossBarStyle style, Component name, float progress) {
		this.style = style;
		this.name = name;
		this.shown = progress;
		this.trail = progress;
	}

	/** Avance l'animation de {@code dt} secondes, vers la vie {@code target} (ignorée pendant la disparition). */
	public void tick(float dt, float target) {
		time += dt;
		if (removing) {
			appear = Math.max(0.0f, appear - dt * FADE_SPEED);
			return;
		}
		appear = Math.min(1.0f, appear + dt * FADE_SPEED);

		if (target < shown - 1.0e-4f && trailHold <= 0.0f) {
			trailHold = TRAIL_HOLD_SECONDS;
		}
		shown += (target - shown) * Math.min(1.0f, dt * SMOOTHING);

		if (trail < shown) {
			trail = shown;
		} else if (trailHold > 0.0f) {
			trailHold -= dt;
		} else {
			trail = Math.max(shown, trail - dt * TRAIL_SPEED);
		}
	}

	/** Avance la petite jauge vers {@code target}. Elle brille un instant quand elle baisse. */
	public void tickGauge(float dt, float target) {
		gaugeFlash = target < gauge - 0.02f ? 1.0f : Math.max(0.0f, gaugeFlash - dt * GAUGE_FLASH_SPEED);
		gauge += (target - gauge) * Math.min(1.0f, dt * SMOOTHING);
	}

	public void setName(Component name) {
		this.name = name;
	}

	public void startRemoving() {
		this.removing = true;
	}

	public boolean isRemoving() {
		return removing;
	}

	public boolean isGone() {
		return removing && appear <= 0.0f;
	}

	public HdBossBarStyle style() {
		return style;
	}

	public Component name() {
		return name;
	}

	public float shown() {
		return Mth.clamp(shown, 0.0f, 1.0f);
	}

	public float trail() {
		return Mth.clamp(trail, 0.0f, 1.0f);
	}

	public float gauge() {
		return Mth.clamp(gauge, 0.0f, 1.0f);
	}

	/** Force de l'éclat de la petite jauge, entre 0 et 1. */
	public float gaugeFlash() {
		return gaugeFlash;
	}

	public float appear() {
		return appear;
	}

	/** Intensité de la pulsation du cristal, entre 0 et 1. */
	public float pulse() {
		float phase = (float) (time / style.pulsePeriod() * Math.PI * 2.0);
		return 0.5f + 0.5f * Mth.sin(phase);
	}
}
