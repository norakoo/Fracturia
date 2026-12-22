package com.norako.fracturia.client.screen.firmament;

import net.minecraft.network.chat.Component;

/** Les deux onglets du Firmament, choisis en haut de l'écran. */
public enum FirmamentTab {
	DIMENSIONS("dimensions"),
	EXECUTORS("executors");

	private final Component title;

	FirmamentTab(String key) {
		this.title = Component.translatable("firmament.fracturia.tab." + key);
	}

	public Component title() {
		return title;
	}
}
