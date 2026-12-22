package com.norako.fracturia.client.screen.options;

import com.norako.fracturia.Fracturia;
import java.util.function.BiFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.ChatOptionsScreen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.OnlineOptionsScreen;
import net.minecraft.client.gui.screens.options.SkinCustomizationScreen;
import net.minecraft.client.gui.screens.options.SoundOptionsScreen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.client.gui.screens.options.controls.ControlsScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * Les catégories de la barre latérale du menu Options, dans l'ordre d'affichage.
 *
 * <p>« Général » et « Fracturia » sont dessinées par {@link FracturiaOptionsScreen} ; les autres
 * sont les écrans de réglages de Minecraft, gardés tels quels (même comportement, compatibles avec
 * les mises à jour) mais affichés dans le cadre de Fracturia par {@link OptionsFrame}.
 */
public enum OptionsCategory {
	GENERAL("general", null, null),
	VIDEO("video", VideoSettingsScreen.class,
		(hub, options) -> new VideoSettingsScreen(hub, Minecraft.getInstance(), options)),
	SOUND("sound", SoundOptionsScreen.class, SoundOptionsScreen::new),
	CONTROLS("controls", ControlsScreen.class, ControlsScreen::new),
	LANGUAGE("language", LanguageSelectScreen.class,
		(hub, options) -> new LanguageSelectScreen(hub, options, Minecraft.getInstance().getLanguageManager())),
	CHAT("chat", ChatOptionsScreen.class, ChatOptionsScreen::new),
	SKIN("skin", SkinCustomizationScreen.class, SkinCustomizationScreen::new),
	ACCESSIBILITY("accessibility", AccessibilityOptionsScreen.class, AccessibilityOptionsScreen::new),
	ONLINE("online", OnlineOptionsScreen.class, OnlineOptionsScreen::new),
	/** Réglages du mod. */
	FRACTURIA("fracturia", null, null);

	private final String key;
	private final @Nullable Class<? extends Screen> screenClass;
	private final @Nullable BiFunction<Screen, Options, Screen> factory;

	OptionsCategory(String key, @Nullable Class<? extends Screen> screenClass, @Nullable BiFunction<Screen, Options, Screen> factory) {
		this.key = key;
		this.screenClass = screenClass;
		this.factory = factory;
	}

	public Component title() {
		return Component.translatable("options.fracturia.category." + key);
	}

	/**
	 * Icône de l'onglet : un sprite {@code textures/gui/sprites/ui/icon/<clé>.png} (48 x 48, affiché
	 * en 12 x 12). Pas d'icône d'objet : les objets ne peuvent pas être dessinés depuis le menu
	 * principal (leurs données ne sont chargées qu'en monde).
	 */
	public Identifier icon() {
		return Fracturia.id("ui/icon/" + key);
	}

	/** Catégorie dessinée par Fracturia (et non un écran de Minecraft). */
	public boolean isOwn() {
		return factory == null;
	}

	/** Crée l'écran de cette catégorie. {@code hub} est le menu Options auquel il se rattache. */
	public Screen create(FracturiaOptionsScreen hub, Options options) {
		if (factory == null) {
			return new FracturiaOptionsScreen(hub.parent(), options, this);
		}
		return factory.apply(hub, options);
	}

	/** La catégorie d'un écran de Minecraft, ou {@code null} si ce n'en est pas une. */
	public static @Nullable OptionsCategory of(Screen screen) {
		for (OptionsCategory category : values()) {
			if (category.screenClass != null && category.screenClass == screen.getClass()) {
				return category;
			}
		}
		for (OptionsCategory category : values()) {
			if (category.screenClass != null && category.screenClass.isInstance(screen)) {
				return category;
			}
		}
		return null;
	}
}
