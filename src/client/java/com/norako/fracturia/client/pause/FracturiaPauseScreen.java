package com.norako.fracturia.client.pause;

import com.norako.fracturia.client.ui.FeaturedButton;
import com.norako.fracturia.client.ui.FracturiaButton;
import com.norako.fracturia.client.ui.ScreenTransition;
import com.norako.fracturia.client.ui.UiAnimation;
import com.norako.fracturia.client.ui.UiRect;
import com.norako.fracturia.client.ui.UiSprites;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.WorldOptionsScreen;
import net.minecraft.client.gui.screens.achievement.StatsScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.dialog.Dialogs;
import net.minecraft.tags.DialogTags;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix3x2fStack;

/**
 * Menu pause de Fracturia, à la place de celui de Minecraft (quand le menu est affiché ;
 * F3 + Échap garde l'écran vanilla).
 *
 * <p>Le jeu reste visible, flouté et assombri. Au centre, une colonne : Reprendre, puis le grand
 * bouton mis en valeur de l'onglet spécial (dimensions et Exécuteurs, étapes suivantes), puis
 * les boutons habituels. Hérite de {@link PauseScreen} pour que le reste du jeu le reconnaisse.
 * Les petits boutons de Minecraft (signaler un bug, avis, amis, signalement) ne sont pas repris ;
 * les interactions sociales restent accessibles avec leur touche.
 */
public class FracturiaPauseScreen extends PauseScreen {
	private static final int COLUMN_WIDTH = 220;
	private static final int BUTTON_HEIGHT = 22;
	private static final int FEATURED_HEIGHT = 40;
	private static final int GAP = 5;
	private static final int SECTION_GAP = 10;
	private static final int TITLE_COLOR = 0xFFF3D68A;
	private static final int VEIL_TOP = 0x07040F;
	private static final int VEIL_BOTTOM = 0x1A0D30;
	private static final float VEIL_ALPHA = 0.55f;
	private static final float OPEN_SLIDE = 10.0f;
	private static final float OPEN_SCALE = 0.96f;
	private static final Tooltip CUSTOM_OPTIONS_TOOLTIP = Tooltip.create(Component.translatable("menu.custom_options.tooltip"));

	private final UiAnimation.FrameClock clock = new UiAnimation.FrameClock();
	private final ScreenTransition transition = new ScreenTransition();
	private int titleY;

	public FracturiaPauseScreen() {
		super(true);
	}

	@Override
	protected void init() {
		Optional<? extends Holder<Dialog>> additions = customAdditions();
		int rows = 1 + 1 + 2 + 1 + (additions.isPresent() ? 1 : 0);
		int columnHeight = font.lineHeight + SECTION_GAP + BUTTON_HEIGHT + SECTION_GAP + FEATURED_HEIGHT + SECTION_GAP
			+ (rows - 2) * (BUTTON_HEIGHT + GAP) - GAP;
		int left = (width - COLUMN_WIDTH) / 2;
		int half = (COLUMN_WIDTH - GAP) / 2;
		titleY = Math.max(8, (height - columnHeight) / 2);
		int y = titleY + font.lineHeight + SECTION_GAP;

		addRenderableWidget(new FracturiaButton(new UiRect(left, y, COLUMN_WIDTH, BUTTON_HEIGHT), Component.translatable("menu.returnToGame"), UiSprites.ICON_PLAY, () -> {
			minecraft.gui.setScreen(null);
			minecraft.mouseHandler.grabMouse();
		}));
		y += BUTTON_HEIGHT + SECTION_GAP;

		// L'onglet spécial, mis en valeur. Il s'ouvrira à l'étape U2b ; pour l'instant il est grisé.
		FeaturedButton codex = addRenderableWidget(new FeaturedButton(new UiRect(left, y, COLUMN_WIDTH, FEATURED_HEIGHT),
			Component.translatable("menu.fracturia.codex"), Component.translatable("menu.fracturia.codex.subtitle"),
			new ItemStack(Items.AMETHYST_CLUSTER), () -> { }));
		codex.active = false;
		codex.setTooltip(Tooltip.create(Component.translatable("menu.fracturia.codex.soon")));
		y += FEATURED_HEIGHT + SECTION_GAP;

		addRenderableWidget(openButton(new UiRect(left, y, half, BUTTON_HEIGHT), Component.translatable("gui.advancements"),
			() -> new AdvancementsScreen(minecraft.player.connection.getAdvancements(), this)));
		addRenderableWidget(openButton(new UiRect(left + COLUMN_WIDTH - half, y, half, BUTTON_HEIGHT), Component.translatable("gui.stats"),
			() -> new StatsScreen(this, minecraft.player.getStats())));
		y += BUTTON_HEIGHT + GAP;

		if (minecraft.level != null) {
			FracturiaButton options = new FracturiaButton(new UiRect(left, y, half, BUTTON_HEIGHT), Component.translatable("menu.options"),
				() -> minecraft.gui.setScreen(new OptionsScreen(this, minecraft.options)));
			addRenderableWidget(options);
			ClientLevel level = minecraft.level;
			addRenderableWidget(openButton(new UiRect(left + COLUMN_WIDTH - half, y, half, BUTTON_HEIGHT), Component.translatable("options.worldOptions.button"),
				() -> new WorldOptionsScreen(this, level)));
			y += BUTTON_HEIGHT + GAP;
		}

		// Boutons ajoutés par le serveur (liens, options personnalisées), comme dans Minecraft.
		if (additions.isPresent()) {
			Holder<Dialog> dialog = additions.get();
			FracturiaButton custom = new FracturiaButton(new UiRect(left, y, COLUMN_WIDTH, BUTTON_HEIGHT), dialog.value().common().computeExternalTitle(),
				() -> minecraft.player.connection.showDialog(dialog, this));
			custom.setTooltip(CUSTOM_OPTIONS_TOOLTIP);
			addRenderableWidget(custom);
			y += BUTTON_HEIGHT + GAP;
		}

		FracturiaButton[] disconnect = new FracturiaButton[1];
		disconnect[0] = new FracturiaButton(new UiRect(left, y, COLUMN_WIDTH, BUTTON_HEIGHT), CommonComponents.disconnectButtonLabel(minecraft.isLocalServer()), UiSprites.ICON_QUIT, () -> {
			disconnect[0].active = false;
			minecraft.getReportingContext().draftReportHandled(minecraft, this, () -> minecraft.disconnectFromWorld(ClientLevel.DEFAULT_QUIT_MESSAGE), true);
		});
		addRenderableWidget(disconnect[0]);
	}

	private FracturiaButton openButton(UiRect rect, Component message, Supplier<Screen> screen) {
		return new FracturiaButton(rect, message, () -> minecraft.gui.setScreen(screen.get()));
	}

	/** Même logique que Minecraft : le bouton ajouté par le serveur au menu pause, s'il y en a un. */
	private Optional<? extends Holder<Dialog>> customAdditions() {
		Registry<Dialog> dialogs = minecraft.player.connection.registryAccess().lookupOrThrow(Registries.DIALOG);
		Optional<? extends HolderSet<Dialog>> custom = dialogs.get(DialogTags.PAUSE_SCREEN_ADDITIONS);
		if (custom.isPresent() && custom.get().size() > 0) {
			return custom.get().size() == 1 ? Optional.of(custom.get().get(0)) : dialogs.get(Dialogs.CUSTOM_OPTIONS);
		}
		return minecraft.player.connection.serverLinks().isEmpty() ? Optional.empty() : dialogs.get(Dialogs.SERVER_LINKS);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		if (minecraft.gui.screen() == this) {
			extractBlurredBackground(graphics);
		}
		float shown = transition.eased();
		graphics.fillGradient(0, 0, width, height, ARGB.color(VEIL_ALPHA * shown, VEIL_TOP), ARGB.color((VEIL_ALPHA + 0.2f) * shown, VEIL_BOTTOM));
		minecraft.gui.hud.extractDeferredSubtitles();
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		transition.tick(clock.tick());
		float shown = transition.eased();
		// Ouverture : la colonne grandit légèrement et remonte en apparaissant.
		// (super dessine aussi les boutons et la notification de musique, comme dans Minecraft.)
		Matrix3x2fStack pose = graphics.pose();
		pose.pushMatrix();
		float scale = OPEN_SCALE + (1.0f - OPEN_SCALE) * shown;
		pose.translate(width / 2.0f, height / 2.0f + (1.0f - shown) * OPEN_SLIDE);
		pose.scale(scale, scale);
		pose.translate(-width / 2.0f, -height / 2.0f);
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		extractTitle(graphics);
		pose.popMatrix();
	}

	/** « Menu du jeu » en doré, entre deux petits traits. */
	private void extractTitle(GuiGraphicsExtractor graphics) {
		Component title = getTitle();
		int textWidth = font.width(title);
		int center = width / 2;
		graphics.text(font, title, center - textWidth / 2, titleY, TITLE_COLOR);
		int lineY = titleY + font.lineHeight / 2 - 1;
		int lineLength = Mth.clamp((COLUMN_WIDTH - textWidth) / 2 - 10, 0, 60);
		graphics.fill(center - textWidth / 2 - 6 - lineLength, lineY, center - textWidth / 2 - 6, lineY + 1, ARGB.color(0.7f, 0x9C7BEA));
		graphics.fill(center + textWidth / 2 + 6, lineY, center + textWidth / 2 + 6 + lineLength, lineY + 1, ARGB.color(0.7f, 0x9C7BEA));
	}
}
