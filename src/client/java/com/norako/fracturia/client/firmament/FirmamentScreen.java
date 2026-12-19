package com.norako.fracturia.client.firmament;

import com.norako.fracturia.client.firmament.dimension.DimensionSystemView;
import com.norako.fracturia.client.firmament.dimension.FirmamentPlanet;
import com.norako.fracturia.client.firmament.dimension.FractureButton;
import com.norako.fracturia.client.ui.FracturiaButton;
import com.norako.fracturia.client.ui.ScreenTransition;
import com.norako.fracturia.client.ui.TabButton;
import com.norako.fracturia.client.ui.UiAnimation;
import com.norako.fracturia.client.ui.UiRect;
import com.norako.fracturia.client.ui.UiSounds;
import com.norako.fracturia.client.ui.background.StarField;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2fStack;

/**
 * Le Firmament, ouvert depuis le menu pause : ce que le joueur sait des dimensions et des
 * Exécuteurs Célestes. Deux onglets en haut de l'écran : Dimensions et Exécuteurs Célestes.
 *
 * <p>L'onglet Dimensions a deux vues : les dimensions « vanilla » (Overworld, Nether, End, Sift),
 * puis, en cliquant sur la fracture, les neuf dimensions célestes autour de la Fracture.
 *
 * <p>Le jeu reste derrière, flouté, sous un ciel étoilé. Échap ou Retour quitte d'abord la vue de
 * la fracture, puis ramène au menu pause.
 */
public class FirmamentScreen extends Screen {
	private static final Component TITLE = Component.translatable("firmament.fracturia.title");
	private static final int TITLE_COLOR = 0xFFF3D68A;
	private static final int LINE_COLOR = 0x9C7BEA;
	private static final int SOON_COLOR = 0xFF8F88AE;
	private static final int CAPTION_COLOR = 0xFFB79CFF;
	private static final int FLASH_COLOR = 0xB07CFF;
	/** Disparition de l'éclair violet quand on passe la fracture. */
	private static final float FLASH_SPEED = 5.0f;
	private static final int SKY_TOP = 0x05030C;
	private static final int SKY_BOTTOM = 0x170A2C;
	private static final float SKY_ALPHA = 0.9f;
	private static final int TITLE_Y = 10;
	private static final int TABS_Y = 24;
	private static final int TAB_HEIGHT = 16;
	private static final int TAB_GAP = 14;
	private static final int CONTENT_TOP = 46;
	private static final int FOOTER_HEIGHT = 32;
	private static final int MARGIN = 14;
	private static final float OPEN_SCALE = 0.96f;
	/** Vitesse du fondu entre deux onglets. */
	private static final float TAB_FADE_SPEED = 9.0f;

	private static final SoundEvent OPEN_SOUND = UiSounds.event("ui.advancements.open");
	private static final SoundEvent CLOSE_SOUND = UiSounds.event("ui.advancements.close");
	private static final SoundEvent TAB_SOUND = UiSounds.event("ui.advancements.category_select");
	private static final SoundEvent FRACTURE_SOUND = UiSounds.event("ui.advancements.open");

	private final Screen parent;
	private final UiAnimation.FrameClock clock = new UiAnimation.FrameClock();
	private final ScreenTransition transition = new ScreenTransition();
	private final StarField stars = new StarField(0xF1A3E47L);
	private final DimensionSystemView vanillaDimensions = new DimensionSystemView(FirmamentPlanet.VANILLA);
	private final DimensionSystemView fractureDimensions = new DimensionSystemView(FirmamentPlanet.FRACTURE);
	private FirmamentTab tab = FirmamentTab.DIMENSIONS;
	/** Vue « derrière la fracture » de l'onglet Dimensions. */
	private boolean beyondFracture;
	private float flash;
	/** Apparition du contenu de l'onglet choisi (repart de 0 à chaque changement d'onglet). */
	private float tabFade = 1.0f;
	private boolean openSoundPlayed;
	private UiRect content = new UiRect(0, 0, 0, 0);

	public FirmamentScreen(Screen parent) {
		super(TITLE);
		this.parent = parent;
	}

	@Override
	protected void init() {
		if (!openSoundPlayed) {
			openSoundPlayed = true;
			UiSounds.play(OPEN_SOUND);
		}
		content = new UiRect(MARGIN, CONTENT_TOP, width - MARGIN * 2, height - CONTENT_TOP - FOOTER_HEIGHT);

		// Onglets, centrés en haut.
		FirmamentTab[] tabs = FirmamentTab.values();
		int total = -TAB_GAP;
		for (FirmamentTab each : tabs) {
			total += TabButton.widthFor(font, each.title()) + TAB_GAP;
		}
		int x = (width - total) / 2;
		for (FirmamentTab each : tabs) {
			int tabWidth = TabButton.widthFor(font, each.title());
			addRenderableWidget(new TabButton(new UiRect(x, TABS_Y, tabWidth, TAB_HEIGHT), each.title(), () -> tab == each, () -> select(each)));
			x += tabWidth + TAB_GAP;
		}

		if (tab == FirmamentTab.DIMENSIONS && !beyondFracture) {
			// La fracture, en bas à droite : elle mène aux neuf dimensions célestes.
			FractureButton fracture = addRenderableWidget(new FractureButton(
				new UiRect(content.right() - FractureButton.WIDTH - 6, content.bottom() - FractureButton.HEIGHT, FractureButton.WIDTH, FractureButton.HEIGHT),
				Component.translatable("firmament.fracturia.fracture"), () -> setBeyondFracture(true)));
			fracture.setTooltip(Tooltip.create(Component.translatable("firmament.fracturia.fracture")
				.append("\n").append(Component.translatable("firmament.fracturia.fracture.enter").withColor(SOON_COLOR))));
		}

		addRenderableWidget(new FracturiaButton(new UiRect(MARGIN, height - FOOTER_HEIGHT + 6, 100, 20), CommonComponents.GUI_BACK, this::onClose));
	}

	private void select(FirmamentTab newTab) {
		tab = newTab;
		tabFade = 0.0f;
		UiSounds.play(TAB_SOUND);
		rebuildWidgets();
	}

	/** Entre dans la fracture, ou en ressort. */
	private void setBeyondFracture(boolean beyond) {
		beyondFracture = beyond;
		tabFade = 0.0f;
		if (beyond) {
			flash = 1.0f;
			UiSounds.play(FRACTURE_SOUND);
		}
		rebuildWidgets();
	}

	/** Échap ou Retour : sortir d'abord de la fracture, puis fermer le Firmament. */
	@Override
	public void onClose() {
		if (beyondFracture && tab == FirmamentTab.DIMENSIONS && !transition.isClosing()) {
			UiSounds.play(UiSounds.BUTTON);
			setBeyondFracture(false);
			return;
		}
		if (!transition.isClosing()) {
			UiSounds.play(CLOSE_SOUND);
		}
		transition.startClosing();
	}

	@Override
	public void tick() {
		super.tick();
		if (transition.isClosed()) {
			minecraft.gui.setScreen(parent);
		}
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		if (minecraft.gui.screen() == this) {
			extractBlurredBackground(graphics);
		}
		float shown = transition.eased();
		graphics.fillGradient(0, 0, width, height, ARGB.color(SKY_ALPHA * shown, SKY_TOP), ARGB.color(SKY_ALPHA * shown, SKY_BOTTOM));
		stars.extract(graphics, new UiRect(0, 0, width, height), shown);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		float dt = clock.tick();
		transition.tick(dt);
		stars.tick(dt);
		(beyondFracture ? fractureDimensions : vanillaDimensions).tick(dt);
		flash = UiAnimation.approach(flash, 0.0f, FLASH_SPEED, dt);
		tabFade = UiAnimation.approach(tabFade, 1.0f, TAB_FADE_SPEED, dt);
		float shown = transition.eased();

		Matrix3x2fStack pose = graphics.pose();
		pose.pushMatrix();
		float scale = OPEN_SCALE + (1.0f - OPEN_SCALE) * shown;
		pose.translate(width / 2.0f, height / 2.0f);
		pose.scale(scale, scale);
		pose.translate(-width / 2.0f, -height / 2.0f);

		extractTitle(graphics, shown);
		// Le contenu de l'onglet arrive en fondu, en remontant légèrement.
		pose.pushMatrix();
		pose.translate(0.0f, (1.0f - tabFade) * 8.0f);
		float contentAlpha = shown * tabFade;
		switch (tab) {
			case DIMENSIONS -> extractDimensions(graphics, mouseX, mouseY, contentAlpha);
			case EXECUTORS -> extractSoon(graphics, contentAlpha);
		}
		pose.popMatrix();
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		pose.popMatrix();
		if (flash > 0.01f) {
			graphics.fill(0, 0, width, height, ARGB.color(flash * 0.45f, FLASH_COLOR));
		}
	}

	private void extractDimensions(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float alpha) {
		if (beyondFracture) {
			int textAlpha = Math.max(4, Math.round(alpha * 255));
			graphics.centeredText(font, Component.translatable("firmament.fracturia.beyond"), width / 2, content.y(), ARGB.color(textAlpha, CAPTION_COLOR));
			fractureDimensions.extract(graphics, font, content, mouseX, mouseY, alpha);
		} else {
			vanillaDimensions.extract(graphics, font, content, mouseX, mouseY, alpha);
		}
	}

	/** « Firmament » en doré, entre deux traits qui s'estompent vers l'extérieur. */
	private void extractTitle(GuiGraphicsExtractor graphics, float alpha) {
		int textWidth = font.width(TITLE);
		int center = width / 2;
		graphics.centeredText(font, TITLE, center, TITLE_Y, ARGB.color(Math.max(4, Math.round(alpha * 255)), TITLE_COLOR));
		int lineY = TITLE_Y + font.lineHeight / 2 - 1;
		int length = Mth.clamp(width / 4, 20, 120);
		for (int i = 0; i < length; i++) {
			int a = Math.round(alpha * 180 * (1.0f - i / (float) length));
			graphics.fill(center - textWidth / 2 - 8 - i, lineY, center - textWidth / 2 - 7 - i, lineY + 1, ARGB.color(a, LINE_COLOR));
			graphics.fill(center + textWidth / 2 + 7 + i, lineY, center + textWidth / 2 + 8 + i, lineY + 1, ARGB.color(a, LINE_COLOR));
		}
	}

	/** Onglet des Exécuteurs Célestes : à venir (étape U2c). */
	private void extractSoon(GuiGraphicsExtractor graphics, float alpha) {
		int textAlpha = Math.max(4, Math.round(alpha * 255));
		graphics.centeredText(font, Component.translatable("firmament.fracturia.executors.soon"), width / 2, content.centerY(), ARGB.color(textAlpha, SOON_COLOR));
	}
}
