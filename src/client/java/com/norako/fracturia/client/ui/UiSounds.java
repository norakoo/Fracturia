package com.norako.fracturia.client.ui;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.client.config.FracturiaClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;

/**
 * Sons d'interface communs à tous les écrans de Fracturia. Ils passent par le canal « Interface »
 * de Minecraft et peuvent être coupés dans {@code config/fracturia/client.json}.
 *
 * <p>Chaque son est déclaré dans {@code assets/fracturia/sounds.json} : un sound designer peut
 * les remplacer en ne changeant que ce fichier.
 */
public final class UiSounds {
	/** Clic sur un bouton. */
	public static final SoundEvent BUTTON = event("ui.button");

	private UiSounds() {
	}

	/** Crée un son d'interface {@code fracturia:<name>}, déclaré dans sounds.json. */
	public static SoundEvent event(String name) {
		return SoundEvent.createVariableRangeEvent(Fracturia.id(name));
	}

	/** Joue un son d'interface, sauf si les sons des menus sont coupés. */
	public static void play(SoundEvent sound) {
		if (!FracturiaClientConfig.menuSounds() || FracturiaClientConfig.menuSoundsVolume() <= 0.0f) {
			return;
		}
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, 1.0f, FracturiaClientConfig.menuSoundsVolume()));
	}
}
