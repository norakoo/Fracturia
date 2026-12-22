package com.norako.fracturia.client.screen.firmament;

import com.norako.fracturia.client.screen.firmament.dimension.DimensionSystemView;
import com.norako.fracturia.client.screen.firmament.dimension.FirmamentPlanet;
import com.norako.fracturia.client.screen.firmament.dimension.FractureButton;
import com.norako.fracturia.client.screen.firmament.executor.ExecutorsView;
import com.norako.fracturia.client.ui.ScreenTransition;
import com.norako.fracturia.client.ui.UiAnimation;
import com.norako.fracturia.client.ui.UiRect;
import com.norako.fracturia.client.ui.UiSounds;
import com.norako.fracturia.client.ui.background.StarField;
import com.norako.fracturia.client.ui.widget.FracturiaButton;
import com.norako.fracturia.client.ui.widget.TabButton;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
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
	private static final int SKY_TOP = 0x05030C;
	private static final int SKY_BOTTOM = 0x170A2C;
	private static final float SKY_ALPHA = 1.0f;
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

	private final Screen parent;
	private final UiAnimation.FrameClock clock = new UiAnimation.FrameClock();
	private final ScreenTransition transition = new ScreenTransition();
	private final StarField stars = new StarField(0xF1A3E47L);
	private final DimensionSystemView vanillaDimensions = new DimensionSystemView(FirmamentPlanet.VANILLA);
	private final DimensionSystemView fractureDimensions = new DimensionSystemView(FirmamentPlanet.FRACTURE);
	private final ExecutorsView executors = new ExecutorsView();
	private FirmamentTab tab = FirmamentTab.DIMENSIONS;
	/** Vue « derrière la fracture » de l'onglet Dimensions. */
	private boolean beyondFracture;
	/** Effet de fissure quand on entre dans la fracture ou qu'on en sort. */
	private final FractureTransition fractureTransition = new FractureTransition();
	/** Où se trouve la fracture à l'écran (point de départ de la fissure). */
	private UiRect fractureRect = new UiRect(0, 0, 0, 0);
	private FractureButton fractureButton;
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
			fractureRect = new UiRect(content.right() - FractureButton.WIDTH - 6, content.bottom() - FractureButton.HEIGHT, FractureButton.WIDTH, FractureButton.HEIGHT);
			fractureButton = addRenderableWidget(new FractureButton(fractureRect,
				Component.translatable("firmament.fracturia.fracture"), this::enterFracture));
			fractureButton.setTooltip(Tooltip.create(Component.translatable("firmament.fracturia.fracture")
				.append("\n").append(Component.translatable("firmament.fracturia.fracture.enter").withColor(SOON_COLOR))));
		}

		addRenderableWidget(new FracturiaButton(new UiRect(MARGIN, height - FOOTER_HEIGHT + 6, 100, 20), CommonComponents.GUI_BACK, this::onClose));
	}

	private void select(FirmamentTab newTab) {
		tab = newTab;
		tabFade = 0.0f;
		if (newTab == FirmamentTab.EXECUTORS) {
			executors.restartAppear();
		}
		UiSounds.play(TAB_SOUND);
		rebuildWidgets();
	}

	/** Une fissure part de la fracture et traverse l'écran ; on passe de l'autre côté. */
	private void enterFracture() {
		if (fractureTransition.isActive()) {
			return;
		}
		// L'infobulle de la fracture disparaît pendant le passage.
		fractureButton.setTooltip(null);
		fractureTransition.start(true, fractureRect.centerX(), fractureRect.centerY(), width * 0.18f, height * 0.1f,
			() -> setBeyondFracture(true));
	}

	/** Une fissure s'ouvre au milieu de la vue de la fracture ; on en ressort vers l'Overworld. */
	private void leaveFracture() {
		if (fractureTransition.isActive()) {
			return;
		}
		fractureTransition.start(false, width * 0.55f, content.y(), width * 0.45f, content.bottom(), () -> setBeyondFracture(false));
	}

	private void setBeyondFracture(boolean beyond) {
		beyondFracture = beyond;
		tabFade = 1.0f;
		rebuildWidgets();
	}

	/** Pendant le passage de la fracture, les clics sont ignorés. */
	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		return fractureTransition.isActive() || super.mouseClicked(event, doubleClick);
	}

	/** Échap ou Retour : sortir d'abord de la fracture, puis fermer le Firmament. */
	@Override
	public void onClose() {
		if (fractureTransition.isActive()) {
			return;
		}
		if (beyondFracture && tab == FirmamentTab.DIMENSIONS && !transition.isClosing()) {
			leaveFracture();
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
		if (tab == FirmamentTab.EXECUTORS) {
			executors.tick(dt);
		} else {
			(beyondFracture ? fractureDimensions : vanillaDimensions).tick(dt);
		}
		fractureTransition.tick(dt);
		tabFade = UiAnimation.approach(tabFade, 1.0f, TAB_FADE_SPEED, dt);
		float shown = transition.eased();

		Matrix3x2fStack pose = graphics.pose();
		pose.pushMatrix();
		float scale = OPEN_SCALE + (1.0f - OPEN_SCALE) * shown;
		pose.translate(width / 2.0f, height / 2.0f);
		pose.scale(scale, scale);
		pose.translate(-width / 2.0f, -height / 2.0f);
		pose.translate(fractureTransition.shake(), 0.0f);

		extractTitle(graphics, shown);
		// Le contenu de l'onglet arrive en fondu, en remontant légèrement.
		pose.pushMatrix();
		pose.translate(0.0f, (1.0f - tabFade) * 8.0f);
		float contentAlpha = shown * tabFade;
		switch (tab) {
			case DIMENSIONS -> extractDimensions(graphics, mouseX, mouseY, contentAlpha);
			case EXECUTORS -> executors.extract(graphics, font, content, mouseX, mouseY, contentAlpha);
		}
		pose.popMatrix();
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		pose.popMatrix();
		if (fractureTransition.isActive()) {
			graphics.nextStratum();
			fractureTransition.extract(graphics, width, height);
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
}
