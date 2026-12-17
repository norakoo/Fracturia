package com.norako.fracturia.client.advancement.sound;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.client.config.FracturiaClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Util;

/**
 * Sons du menu des avancements. Ils passent par le canal « Interface » de Minecraft et peuvent
 * être coupés dans {@code config/fracturia/client.json}.
 *
 * <p>Chaque son a son propre nom ({@code fracturia:ui.advancements.*}) déclaré dans
 * {@code assets/fracturia/sounds.json}. Pour l'instant ils jouent des sons de Minecraft ; un
 * sound designer pourra les remplacer en ne changeant que ce fichier.
 */
public final class AdvancementSounds {
	public static final SoundEvent OPEN = event("open");
	public static final SoundEvent CLOSE = event("close");
	public static final SoundEvent TAB_HOVER = event("tab_hover");
	public static final SoundEvent CATEGORY_SELECT = event("category_select");
	public static final SoundEvent ADVANCEMENT_SELECT = event("advancement_select");
	public static final SoundEvent BUTTON = event("button");

	/** Écart minimal entre deux sons de survol, pour ne jamais crépiter en passant vite sur les onglets. */
	private static final long HOVER_COOLDOWN_MS = 90L;
	private static long lastHover;

	private AdvancementSounds() {
	}

	private static SoundEvent event(String name) {
		return SoundEvent.createVariableRangeEvent(Fracturia.id("ui.advancements." + name));
	}

	public static void play(SoundEvent sound) {
		if (!FracturiaClientConfig.menuSounds() || FracturiaClientConfig.menuSoundsVolume() <= 0.0f) {
			return;
		}
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, 1.0f, FracturiaClientConfig.menuSoundsVolume()));
	}

	public static void playTabHover() {
		long now = Util.getMillis();
		if (now - lastHover >= HOVER_COOLDOWN_MS) {
			lastHover = now;
			play(TAB_HOVER);
		}
	}
}
