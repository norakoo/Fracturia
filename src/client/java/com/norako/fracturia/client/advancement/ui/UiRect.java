package com.norako.fracturia.client.advancement.ui;

/**
 * Rectangle en pixels d'interface.
 */
public record UiRect(int x, int y, int width, int height) {
	public int right() {
		return x + width;
	}

	public int bottom() {
		return y + height;
	}

	public int centerX() {
		return x + width / 2;
	}

	public int centerY() {
		return y + height / 2;
	}

	public boolean contains(double px, double py) {
		return px >= x && px < right() && py >= y && py < bottom();
	}

	/** Le même rectangle rétréci de {@code margin} pixels de chaque côté. */
	public UiRect inset(int margin) {
		return new UiRect(x + margin, y + margin, Math.max(0, width - 2 * margin), Math.max(0, height - 2 * margin));
	}
}
