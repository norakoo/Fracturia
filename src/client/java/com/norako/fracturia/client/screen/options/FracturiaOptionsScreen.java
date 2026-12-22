package com.norako.fracturia.client.screen.options;

import com.mojang.serialization.Codec;
import com.norako.fracturia.client.config.FracturiaClientConfig;
import com.norako.fracturia.client.ui.theme.UiTheme;
import com.norako.fracturia.client.ui.theme.UiThemes;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.CreditsAndAttributionScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import net.minecraft.client.gui.screens.telemetry.TelemetryInfoScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.repository.PackRepository;

/**
 * Menu Options de Fracturia, à la place de celui de Minecraft.
 *
 * <p>C'est la « racine » du menu : il garde l'écran d'où l'on vient ({@link #parent()}) et affiche
 * les catégories dessinées par Fracturia (Général, Fracturia). Les autres catégories sont les
 * écrans de Minecraft, rattachés à cet écran ; {@link OptionsFrame} leur ajoute la barre latérale
 * et le décor. Quitter n'importe quelle catégorie (Échap, Terminé) ramène directement à
 * {@link #parent()}.
 */
public class FracturiaOptionsScreen extends OptionsSubScreen {
	private static final Tooltip TELEMETRY_DISABLED_TOOLTIP = Tooltip.create(Component.translatable("options.telemetry.disabled"));

	private final OptionsCategory category;

	public FracturiaOptionsScreen(Screen parent, Options options, OptionsCategory category) {
		super(parent, options, category.title());
		this.category = category;
	}

	/** Ouvre le menu Options directement sur une catégorie (raccourcis du menu principal). */
	public static Screen open(Screen parent, OptionsCategory category) {
		Options options = Minecraft.getInstance().options;
		FracturiaOptionsScreen hub = new FracturiaOptionsScreen(parent, options, category.isOwn() ? category : OptionsCategory.GENERAL);
		return category.isOwn() ? hub : category.create(hub, options);
	}

	/** L'écran d'où l'on a ouvert les options (menu principal, menu pause...). */
	public Screen parent() {
		return lastScreen;
	}

	public OptionsCategory category() {
		return category;
	}

	@Override
	protected void addOptions() {
		switch (category) {
			case FRACTURIA -> addFracturiaOptions();
			default -> addGeneralOptions();
		}
	}

	/** Ce qui restait sur l'écran Options de Minecraft une fois les catégories mises à part. */
	private void addGeneralOptions() {
		list.addBig(options.fov());
		list.addSmall(
			openButton(Component.translatable("options.resourcepack"), () -> new PackSelectionScreen(minecraft.getResourcePackRepository(), this::applyPacks,
				minecraft.getResourcePackDirectory(), Component.translatable("resourcePack.title"))),
			openButton(Component.translatable("options.credits_and_attribution"), () -> new CreditsAndAttributionScreen(this)));
		Button telemetry = openButton(Component.translatable("options.telemetry"), () -> new TelemetryInfoScreen(this, options));
		if (!minecraft.allowsTelemetry()) {
			telemetry.active = false;
			telemetry.setTooltip(TELEMETRY_DISABLED_TOOLTIP);
		}
		list.addSmall(telemetry, null);
	}

	/** Réglages propres au mod, enregistrés dans {@code config/fracturia/client.json}. */
	private void addFracturiaOptions() {
		list.addHeader(Component.translatable("options.fracturia.header.menus"));
		OptionInstance<Boolean> menuSounds = OptionInstance.createBoolean("options.fracturia.menu_sounds",
			OptionInstance.cachedConstantTooltip(Component.translatable("options.fracturia.menu_sounds.tooltip")),
			FracturiaClientConfig.menuSounds(), FracturiaClientConfig::setMenuSounds);
		OptionInstance<Double> menuVolume = new OptionInstance<>("options.fracturia.menu_sounds_volume", OptionInstance.noTooltip(),
			(caption, value) -> Options.genericValueLabel(caption, Component.literal(Math.round(value * 100) + "%")),
			OptionInstance.UnitDouble.INSTANCE, (double) FracturiaClientConfig.menuSoundsVolume(),
			value -> FracturiaClientConfig.setMenuSoundsVolume(value.floatValue()));
		list.addSmall(menuSounds, menuVolume);

		// Thème de l'interface en jeu : Automatique (selon la dimension) ou un thème débloqué.
		list.addHeader(Component.translatable("options.fracturia.header.interface"));
		OptionInstance<UiTheme> theme = new OptionInstance<>("options.fracturia.ui_theme",
			OptionInstance.cachedConstantTooltip(Component.translatable("options.fracturia.ui_theme.tooltip")),
			(caption, value) -> value.displayName(),
			new OptionInstance.Enum<>(UiThemes.choices(), Codec.STRING.xmap(UiTheme::byKey, UiTheme::key)),
			FracturiaClientConfig.uiTheme(), FracturiaClientConfig::setUiTheme);
		list.addSmall(theme, null);
	}

	private void applyPacks(PackRepository repository) {
		options.updateResourcePacks(repository);
		minecraft.gui.setScreen(this);
	}

	private Button openButton(Component message, Supplier<Screen> screen) {
		return Button.builder(message, button -> minecraft.gui.setScreen(screen.get())).build();
	}

	@Override
	public void removed() {
		super.removed();
		FracturiaClientConfig.save();
	}
}
