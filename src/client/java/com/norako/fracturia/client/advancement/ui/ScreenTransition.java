package com.norako.fracturia.client.advancement.ui;

/**
 * Animation d'ouverture et de fermeture d'un écran, au temps réel écoulé.
 * {@link #eased()} vaut 0 quand l'écran est caché et 1 quand il est entièrement affiché.
 */
public final class ScreenTransition {
	private static final float OPEN_DURATION = 0.22f;
	private static final float CLOSE_DURATION = 0.14f;

	private float progress;
	private boolean closing;

	public void tick(float dt) {
		if (closing) {
			progress = Math.max(0.0f, progress - dt / CLOSE_DURATION);
		} else {
			progress = Math.min(1.0f, progress + dt / OPEN_DURATION);
		}
	}

	public void startClosing() {
		closing = true;
	}

	public boolean isClosing() {
		return closing;
	}

	/** La fermeture est terminée : on peut quitter l'écran. */
	public boolean isClosed() {
		return closing && progress <= 0.0f;
	}

	/** Avancement adouci (départ rapide, arrivée douce). */
	public float eased() {
		float inverse = 1.0f - progress;
		return 1.0f - inverse * inverse * inverse;
	}
}
