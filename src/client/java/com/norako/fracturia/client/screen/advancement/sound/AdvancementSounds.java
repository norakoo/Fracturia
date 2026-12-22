package com.norako.fracturia.client.screen.advancement.sound;

import com.norako.fracturia.client.ui.UiSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Util;

/**
 * Sons propres au menu des avancements ({@code fracturia:ui.advancements.*}, déclarés dans
 * {@code assets/fracturia/sounds.json}). Ils passent par {@link UiSounds}, donc suivent le même
 * réglage que les autres sons de menu.
 */
public final class AdvancementSounds {
	public static final SoundEvent OPEN = event("open");
	public static final SoundEvent CLOSE = event("close");
	public static final SoundEvent TAB_HOVER = event("tab_hover");
	public static final SoundEvent CATEGORY_SELECT = event("category_select");
	public static final SoundEvent ADVANCEMENT_SELECT = event("advancement_select");

	/** Écart minimal entre deux sons de survol, pour ne jamais crépiter en passant vite sur les onglets. */
	private static final long HOVER_COOLDOWN_MS = 90L;
	private static long lastHover;

	private AdvancementSounds() {
	}

	private static SoundEvent event(String name) {
		return UiSounds.event("ui.advancements." + name);
	}

	public static void play(SoundEvent sound) {
		UiSounds.play(sound);
	}

	public static void playTabHover() {
		long now = Util.getMillis();
		if (now - lastHover >= HOVER_COOLDOWN_MS) {
			lastHover = now;
			play(TAB_HOVER);
		}
	}
}
