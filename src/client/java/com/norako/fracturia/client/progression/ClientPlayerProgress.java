package com.norako.fracturia.client.progression;

import com.norako.fracturia.client.ui.theme.UiTheme;
import com.norako.fracturia.network.payload.PlayerProgressPayload;
import com.norako.fracturia.progression.PlayerProgress;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Progression Fracturia du joueur, reçue du serveur ({@link PlayerProgressPayload}).
 * Lue par les écrans (onglet des dimensions et des Exécuteurs du menu pause, thèmes d'interface).
 * Vide tant que rien n'est reçu (serveur sans Fracturia, par exemple).
 */
public final class ClientPlayerProgress {
	private static final SystemToast.SystemToastId THEME_UNLOCKED = new SystemToast.SystemToastId();
	private static PlayerProgress progress = PlayerProgress.EMPTY;
	/** Faux jusqu'à la première réception : celle-ci donne tout d'un coup et ne doit rien annoncer. */
	private static boolean received;

	private ClientPlayerProgress() {
	}

	public static PlayerProgress get() {
		return progress;
	}

	public static void update(PlayerProgressPayload payload) {
		PlayerProgress previous = progress;
		progress = payload.toProgress();
		if (received) {
			announceUnlockedThemes(previous, progress);
		}
		received = true;
	}

	public static void clear() {
		progress = PlayerProgress.EMPTY;
		received = false;
	}

	/** Première visite d'une dimension qui a un thème : « Thème débloqué ! ». */
	private static void announceUnlockedThemes(PlayerProgress previous, PlayerProgress current) {
		for (UiTheme theme : UiTheme.values()) {
			Identifier dimension = theme.dimension();
			if (dimension != null && current.hasVisited(dimension) && !previous.hasVisited(dimension)) {
				SystemToast.add(Minecraft.getInstance().gui.toastManager(), THEME_UNLOCKED,
					Component.translatable("toast.fracturia.theme_unlocked"),
					Component.translatable("toast.fracturia.theme_unlocked.detail", theme.displayName()));
			}
		}
	}
}
