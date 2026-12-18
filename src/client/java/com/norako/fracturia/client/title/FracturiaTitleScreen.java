package com.norako.fracturia.client.title;

import com.mojang.authlib.minecraft.BanDetails;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.client.advancement.background.CategoryThemes;
import com.norako.fracturia.client.ui.FracturiaButton;
import com.norako.fracturia.client.ui.ScreenTransition;
import com.norako.fracturia.client.ui.UiAnimation;
import com.norako.fracturia.client.ui.UiRect;
import com.norako.fracturia.client.ui.background.ParallaxBackground;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.SharedConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlainTextButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.CreditsAndAttributionScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import org.joml.Matrix3x2fStack;
import org.jspecify.annotations.Nullable;

/**
 * Menu principal de Fracturia, à la place de celui de Minecraft.
 *
 * <p>Plein écran : le décor animé (parallaxe + particules) défile doucement et suit un peu la
 * souris ; à gauche, une colonne épurée avec le titre et les boutons. Les boutons ouvrent les
 * mêmes écrans que Minecraft (solo, multijoueur, options...). Realms, les amis et les phrases
 * jaunes ne sont pas repris.
 */
public class FracturiaTitleScreen extends Screen {
	private static final Component TITLE = Component.translatable("narrator.screen.title");
	private static final Component COPYRIGHT_TEXT = Component.translatable("title.credits");

	private static final int MARGIN = 28;
	private static final int BUTTON_WIDTH = 150;
	private static final int BUTTON_HEIGHT = 20;
	private static final int BUTTON_GAP = 4;
	private static final int TITLE_SCALE = 3;
	private static final int TITLE_COLOR = 0xFFF3D68A;
	private static final int SUBTITLE_COLOR = 0xFFB8AED6;
	private static final int FOOTER_COLOR = 0xFF8A82A8;
	/** Bande sombre à gauche, derrière la colonne : largeur au-delà des boutons et opacité maximale. */
	private static final int SHADE_EXTRA = 90;
	private static final float SHADE_ALPHA = 0.78f;
	private static final int SHADE_COLOR = 0x07040F;

	/** Défilement automatique du décor (pixels par seconde) et part du mouvement de la souris. */
	private static final float DRIFT_SPEED = 6.0f;
	private static final float MOUSE_PARALLAX = 0.08f;
	private static final float MOUSE_FOLLOW_SPEED = 3.0f;
	/** La colonne glisse depuis la gauche à l'ouverture. */
	private static final float OPEN_SLIDE = 14.0f;
	/** Au lancement du jeu : fondu depuis le noir. */
	private static final float STARTUP_FADE_DURATION = 1.2f;

	private final ParallaxBackground background = new ParallaxBackground();
	private final UiAnimation.FrameClock clock = new UiAnimation.FrameClock();
	private final ScreenTransition transition = new ScreenTransition();
	private final boolean startupFade;
	private float startupFadeProgress;
	private float drift;
	private float mouseShiftX;
	private float mouseShiftY;
	private boolean backgroundReady;
	private int columnTop;

	public FracturiaTitleScreen(boolean startupFade) {
		super(TITLE);
		this.startupFade = startupFade;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	@Override
	protected void init() {
		if (!backgroundReady) {
			// Ambiance TEMPORAIRE : celle de la catégorie Fracturia, en attendant le décor de la DA.
			background.setTheme(CategoryThemes.forCategory("fracturia"), 0.0f, 0.0f, true);
			backgroundReady = true;
		}

		int titleBlock = font.lineHeight * TITLE_SCALE + 4 + font.lineHeight + 18;
		int buttonsBlock = 5 * BUTTON_HEIGHT + 4 * BUTTON_GAP;
		columnTop = Math.max(MARGIN / 2, (height - titleBlock - buttonsBlock) / 2);
		int y = columnTop + titleBlock;

		addRenderableWidget(new FracturiaButton(row(y), Component.translatable("menu.singleplayer"),
			() -> minecraft.gui.setScreen(new SelectWorldScreen(this))));
		y += BUTTON_HEIGHT + BUTTON_GAP;

		Component multiplayerDisabled = multiplayerDisabledReason();
		FracturiaButton multiplayer = addRenderableWidget(new FracturiaButton(row(y), Component.translatable("menu.multiplayer"), () -> {
			Screen screen = minecraft.options.skipMultiplayerWarning ? new JoinMultiplayerScreen(this) : new SafetyScreen(this);
			minecraft.gui.setScreen(screen);
		}));
		multiplayer.active = multiplayerDisabled == null;
		if (multiplayerDisabled != null) {
			multiplayer.setTooltip(Tooltip.create(multiplayerDisabled));
		}
		y += BUTTON_HEIGHT + BUTTON_GAP;

		addRenderableWidget(new FracturiaButton(row(y), Component.translatable("menu.options"),
			() -> minecraft.gui.setScreen(new OptionsScreen(this, minecraft.options))));
		y += BUTTON_HEIGHT + BUTTON_GAP;

		int half = (BUTTON_WIDTH - BUTTON_GAP) / 2;
		addRenderableWidget(new FracturiaButton(new UiRect(MARGIN, y, half, BUTTON_HEIGHT), Component.translatable("options.language"),
			() -> minecraft.gui.setScreen(new LanguageSelectScreen(this, minecraft.options, minecraft.getLanguageManager()))));
		addRenderableWidget(new FracturiaButton(new UiRect(MARGIN + BUTTON_WIDTH - half, y, half, BUTTON_HEIGHT), Component.translatable("options.accessibility"),
			() -> minecraft.gui.setScreen(new AccessibilityOptionsScreen(this, minecraft.options))));
		y += BUTTON_HEIGHT + BUTTON_GAP;

		addRenderableWidget(new FracturiaButton(row(y), Component.translatable("menu.quit"), () -> minecraft.stop()));

		int copyrightWidth = font.width(COPYRIGHT_TEXT);
		addRenderableWidget(new PlainTextButton(width - copyrightWidth - 4, height - 12, copyrightWidth, 10, COPYRIGHT_TEXT,
			button -> minecraft.gui.setScreen(new CreditsAndAttributionScreen(this)), font));
	}

	private UiRect row(int y) {
		return new UiRect(MARGIN, y, BUTTON_WIDTH, BUTTON_HEIGHT);
	}

	/** Même logique que Minecraft : pourquoi le multijoueur est bloqué, ou {@code null} s'il ne l'est pas. */
	private @Nullable Component multiplayerDisabledReason() {
		if (minecraft.allowsMultiplayer()) {
			return null;
		}
		if (minecraft.isNameBanned()) {
			return Component.translatable("title.multiplayer.disabled.banned.name");
		}
		BanDetails ban = minecraft.multiplayerBan();
		if (ban != null) {
			return ban.expires() != null
				? Component.translatable("title.multiplayer.disabled.banned.temporary")
				: Component.translatable("title.multiplayer.disabled.banned.permanent");
		}
		return Component.translatable("title.multiplayer.disabled");
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		// Le décor est dessiné dans extractRenderState, avant les boutons.
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		float dt = clock.tick();
		transition.tick(dt);
		background.tick(dt);
		startupFadeProgress = Math.min(1.0f, startupFadeProgress + dt / STARTUP_FADE_DURATION);
		drift += DRIFT_SPEED * dt;
		mouseShiftX = UiAnimation.approach(mouseShiftX, (mouseX - width / 2.0f) * MOUSE_PARALLAX, MOUSE_FOLLOW_SPEED, dt);
		mouseShiftY = UiAnimation.approach(mouseShiftY, (mouseY - height / 2.0f) * MOUSE_PARALLAX, MOUSE_FOLLOW_SPEED, dt);

		UiRect screen = new UiRect(0, 0, width, height);
		background.extract(graphics, screen, drift + mouseShiftX, mouseShiftY);
		extractShade(graphics);

		// La colonne (titre + boutons) glisse depuis la gauche en apparaissant.
		float shown = transition.eased();
		Matrix3x2fStack pose = graphics.pose();
		pose.pushMatrix();
		pose.translate(-(1.0f - shown) * OPEN_SLIDE, 0.0f);
		extractTitle(graphics);
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		pose.popMatrix();
		extractFooter(graphics);

		float veil = startupFade ? 1.0f - easeOut(startupFadeProgress) : 0.0f;
		if (veil > 0.0f) {
			graphics.nextStratum();
			graphics.fill(0, 0, width, height, ARGB.color(veil, 0x000000));
		}
	}

	/** Bande sombre à gauche qui s'efface vers la droite : les boutons restent lisibles sur le décor. */
	private void extractShade(GuiGraphicsExtractor graphics) {
		int solid = MARGIN + BUTTON_WIDTH / 2;
		int end = MARGIN + BUTTON_WIDTH + SHADE_EXTRA;
		graphics.fill(0, 0, solid, height, ARGB.color(SHADE_ALPHA, SHADE_COLOR));
		for (int x = solid; x < end; x += 2) {
			float t = (x - solid) / (float) (end - solid);
			float alpha = SHADE_ALPHA * (1.0f - t) * (1.0f - t);
			graphics.fill(x, 0, x + 2, height, ARGB.color(alpha, SHADE_COLOR));
		}
	}

	/** Titre TEMPORAIRE en texte agrandi, en attendant le logo de la DA. */
	private void extractTitle(GuiGraphicsExtractor graphics) {
		Matrix3x2fStack pose = graphics.pose();
		pose.pushMatrix();
		pose.translate(MARGIN, columnTop);
		pose.scale(TITLE_SCALE, TITLE_SCALE);
		graphics.text(font, Component.translatable("menu.fracturia.title"), 0, 0, TITLE_COLOR);
		pose.popMatrix();
		graphics.text(font, Component.translatable("menu.fracturia.subtitle"), MARGIN + 1, columnTop + font.lineHeight * TITLE_SCALE + 4, SUBTITLE_COLOR);
	}

	private void extractFooter(GuiGraphicsExtractor graphics) {
		String fracturiaVersion = FabricLoader.getInstance().getModContainer(Fracturia.MOD_ID)
			.map(mod -> mod.getMetadata().getVersion().getFriendlyString())
			.orElse("?");
		Component footer = Component.translatable("menu.fracturia.version", fracturiaVersion, SharedConstants.getCurrentVersion().name());
		graphics.text(font, footer, 4, height - 12, FOOTER_COLOR);
	}

	private static float easeOut(float t) {
		float inverse = 1.0f - t;
		return 1.0f - inverse * inverse * inverse;
	}
}
