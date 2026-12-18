package com.norako.fracturia.client.title;

import com.mojang.authlib.minecraft.BanDetails;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.client.ui.FracturiaButton;
import com.norako.fracturia.client.ui.ScreenTransition;
import com.norako.fracturia.client.ui.UiAnimation;
import com.norako.fracturia.client.ui.UiRect;
import com.norako.fracturia.client.ui.UiSprites;
import com.norako.fracturia.client.ui.background.AmbientParticles;
import com.norako.fracturia.client.ui.background.ParticleStyle;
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
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2fStack;
import org.jspecify.annotations.Nullable;

/**
 * Menu principal de Fracturia, à la place de celui de Minecraft.
 *
 * <p>À droite, l'illustration du boss de la version ({@link VersionArt#BOSS}) occupe toute la
 * hauteur : elle « respire » lentement et suit un peu la souris, avec des particules par-dessus.
 * À gauche, sur un dégradé sombre, une colonne avec le logo de la version, des séparateurs ornés
 * et les boutons. Les boutons ouvrent les mêmes écrans que Minecraft (solo, multijoueur, options...).
 * Realms, les amis et les phrases jaunes ne sont pas repris.
 */
public class FracturiaTitleScreen extends Screen {
	private static final Component TITLE = Component.translatable("narrator.screen.title");
	private static final Component COPYRIGHT_TEXT = Component.translatable("title.credits");

	// Colonne de gauche.
	private static final int MARGIN = 24;
	private static final int BUTTON_WIDTH = 190;
	private static final int BUTTON_HEIGHT = 22;
	private static final int BUTTON_GAP = 5;
	private static final int BUTTON_ROWS = 5;
	private static final int LOGO_MAX_WIDTH = 236;
	/** Hauteur d'un séparateur orné, marges comprises. */
	private static final int DIVIDER_HEIGHT = 15;
	private static final int FOOTER_HEIGHT = 24;

	// Couleurs.
	private static final int BASE_TOP = 0x0B0618;
	private static final int BASE_BOTTOM = 0x1A0D30;
	private static final int SHADE_COLOR = 0x07040F;
	private static final float SHADE_ALPHA = 0.92f;
	/** Largeur du dégradé sombre de gauche, et du fondu du bord gauche de l'illustration. */
	private static final int SHADE_FADE_WIDTH = 150;
	private static final int ART_EDGE_FADE = 60;
	private static final int DIVIDER_COLOR = 0x9C7BEA;
	private static final int DIVIDER_GEM = 0xFFE4D8FF;
	private static final int DIVIDER_GEM_CORE = 0xFFB08CFF;
	private static final int FOOTER_COLOR = 0xFFB8AED6;

	// Animations.
	/** L'illustration est un peu plus grande que l'écran et « respire » (zoom lent). */
	private static final float ART_ZOOM = 1.06f;
	private static final float ART_BREATH = 0.015f;
	private static final float ART_BREATH_SPEED = 0.25f;
	/** Position verticale de l'illustration quand elle dépasse : 0 = haut, 0,5 = centre. */
	private static final float ART_VERTICAL_ANCHOR = 0.3f;
	private static final float MOUSE_PARALLAX = 0.03f;
	private static final float MOUSE_FOLLOW_SPEED = 3.0f;
	private static final float LOGO_FLOAT = 1.5f;
	private static final float LOGO_FLOAT_SPEED = 1.3f;
	private static final float OPEN_SLIDE = 14.0f;
	private static final float STARTUP_FADE_DURATION = 1.4f;
	private static final ParticleStyle PARTICLES = new ParticleStyle(0xFFC9A8FF, 0xFFF3D68A, 40, 3.0f, -6.0f, 3.0f, true, 0.6f);

	private final UiAnimation.FrameClock clock = new UiAnimation.FrameClock();
	private final ScreenTransition transition = new ScreenTransition();
	private final AmbientParticles particles = new AmbientParticles();
	private final boolean startupFade;
	private float startupFadeProgress;
	private float time;
	private float mouseShiftX;
	private float mouseShiftY;

	// Mise en page, calculée dans init().
	private int columnCenter;
	private int logoX;
	private int logoY;
	private int logoWidth;
	private int logoHeight;
	private int topDividerY;
	private int bottomDividerY;
	private int shadeEnd;

	public FracturiaTitleScreen(boolean startupFade) {
		super(TITLE);
		this.startupFade = startupFade;
		particles.setStyle(PARTICLES);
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
		columnCenter = MARGIN + BUTTON_WIDTH / 2;
		int buttonsBlock = BUTTON_ROWS * BUTTON_HEIGHT + (BUTTON_ROWS - 1) * BUTTON_GAP;
		// Le logo prend la place qui reste en hauteur, sans dépasser LOGO_MAX_WIDTH ni la moitié de l'écran.
		int logoSpace = height - buttonsBlock - 2 * DIVIDER_HEIGHT - FOOTER_HEIGHT - 8;
		logoWidth = Math.min(LOGO_MAX_WIDTH, Math.min(width / 2, Math.round(logoSpace * VersionArt.LOGO.aspect())));
		logoWidth = Math.max(logoWidth, 80);
		logoHeight = Math.round(logoWidth / VersionArt.LOGO.aspect());
		int columnHeight = logoHeight + 2 * DIVIDER_HEIGHT + buttonsBlock;
		int top = Math.max(4, (height - FOOTER_HEIGHT - columnHeight) / 2 + 4);
		columnCenter = Math.max(columnCenter, MARGIN + logoWidth / 2);
		logoX = columnCenter - logoWidth / 2;
		logoY = top;
		topDividerY = logoY + logoHeight;
		int y = topDividerY + DIVIDER_HEIGHT;
		bottomDividerY = y + buttonsBlock;
		shadeEnd = columnCenter + Math.max(logoWidth, BUTTON_WIDTH) / 2 + 110;

		addRenderableWidget(new FracturiaButton(row(y), Component.translatable("menu.singleplayer"), UiSprites.ICON_PLAY,
			() -> minecraft.gui.setScreen(new SelectWorldScreen(this))));
		y += BUTTON_HEIGHT + BUTTON_GAP;

		Component multiplayerDisabled = multiplayerDisabledReason();
		FracturiaButton multiplayer = addRenderableWidget(new FracturiaButton(row(y), Component.translatable("menu.multiplayer"), UiSprites.ICON_MULTIPLAYER, () -> {
			Screen screen = minecraft.options.skipMultiplayerWarning ? new JoinMultiplayerScreen(this) : new SafetyScreen(this);
			minecraft.gui.setScreen(screen);
		}));
		multiplayer.active = multiplayerDisabled == null;
		if (multiplayerDisabled != null) {
			multiplayer.setTooltip(Tooltip.create(multiplayerDisabled));
		}
		y += BUTTON_HEIGHT + BUTTON_GAP;

		addRenderableWidget(new FracturiaButton(row(y), Component.translatable("menu.options"), UiSprites.ICON_OPTIONS,
			() -> minecraft.gui.setScreen(new OptionsScreen(this, minecraft.options))));
		y += BUTTON_HEIGHT + BUTTON_GAP;

		int left = columnCenter - BUTTON_WIDTH / 2;
		int half = (BUTTON_WIDTH - BUTTON_GAP) / 2;
		addRenderableWidget(new FracturiaButton(new UiRect(left, y, half, BUTTON_HEIGHT), Component.translatable("options.language"), UiSprites.ICON_LANGUAGE,
			() -> minecraft.gui.setScreen(new LanguageSelectScreen(this, minecraft.options, minecraft.getLanguageManager()))));
		addRenderableWidget(new FracturiaButton(new UiRect(left + BUTTON_WIDTH - half, y, half, BUTTON_HEIGHT), Component.translatable("menu.fracturia.accessibility"), UiSprites.ICON_ACCESSIBILITY,
			() -> minecraft.gui.setScreen(new AccessibilityOptionsScreen(this, minecraft.options))));
		y += BUTTON_HEIGHT + BUTTON_GAP;

		addRenderableWidget(new FracturiaButton(row(y), Component.translatable("menu.quit"), UiSprites.ICON_QUIT, () -> minecraft.stop()));

		int copyrightWidth = font.width(COPYRIGHT_TEXT);
		addRenderableWidget(new PlainTextButton(width - copyrightWidth - 4, height - 12, copyrightWidth, 10, COPYRIGHT_TEXT,
			button -> minecraft.gui.setScreen(new CreditsAndAttributionScreen(this)), font));
	}

	private UiRect row(int y) {
		return new UiRect(columnCenter - BUTTON_WIDTH / 2, y, BUTTON_WIDTH, BUTTON_HEIGHT);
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
		// Tout le décor est dessiné dans extractRenderState, avant les boutons.
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		float dt = clock.tick();
		time += dt;
		transition.tick(dt);
		particles.tick(dt);
		startupFadeProgress = Math.min(1.0f, startupFadeProgress + dt / STARTUP_FADE_DURATION);
		mouseShiftX = UiAnimation.approach(mouseShiftX, (mouseX - width / 2.0f) * MOUSE_PARALLAX, MOUSE_FOLLOW_SPEED, dt);
		mouseShiftY = UiAnimation.approach(mouseShiftY, (mouseY - height / 2.0f) * MOUSE_PARALLAX, MOUSE_FOLLOW_SPEED, dt);

		extractArt(graphics);
		particles.extract(graphics, new UiRect(0, 0, width, height), mouseShiftX * 3.0f, mouseShiftY * 3.0f, 1.0f);
		extractShade(graphics);

		// La colonne glisse depuis la gauche en apparaissant.
		float shown = transition.eased();
		Matrix3x2fStack pose = graphics.pose();
		pose.pushMatrix();
		pose.translate(-(1.0f - shown) * OPEN_SLIDE, 0.0f);
		extractLogo(graphics);
		extractDivider(graphics, topDividerY + DIVIDER_HEIGHT / 2);
		extractDivider(graphics, bottomDividerY + DIVIDER_HEIGHT / 2);
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		pose.popMatrix();
		extractFooter(graphics);

		float veil = startupFade ? 1.0f - easeOut(startupFadeProgress) : 0.0f;
		if (veil > 0.0f) {
			graphics.nextStratum();
			graphics.fill(0, 0, width, height, ARGB.color(veil, 0x000000));
		}
	}

	/**
	 * Fond sombre, puis l'illustration du boss calée à droite. Elle couvre toujours toute la
	 * hauteur ET tout l'espace à droite de la colonne (quitte à être rognée en haut et en bas sur
	 * les écrans très larges), et son bord gauche se fond dans le dégradé.
	 */
	private void extractArt(GuiGraphicsExtractor graphics) {
		graphics.fillGradient(0, 0, width, height, ARGB.opaque(BASE_TOP), ARGB.opaque(BASE_BOTTOM));
		VersionArt art = VersionArt.BOSS;
		float zoom = ART_ZOOM + ART_BREATH * Mth.sin(time * ART_BREATH_SPEED * Mth.TWO_PI);
		int artLeft = artLeft();
		float coverWidth = Math.max(height * art.aspect(), width - artLeft);
		float artWidth = coverWidth * zoom;
		float artHeight = artWidth / art.aspect();
		// Calée à droite ; le surplus dû au zoom est partagé de chaque côté pour ne jamais laisser de vide.
		float artX = width - artWidth + (artWidth - coverWidth) / 2.0f - mouseShiftX;
		// Si l'image dépasse en hauteur, on garde plutôt le haut (la tête du boss).
		float artY = (height - artHeight) * ART_VERTICAL_ANCHOR - mouseShiftY;
		Matrix3x2fStack pose = graphics.pose();
		pose.pushMatrix();
		pose.translate(artX, artY);
		pose.scale(artWidth / art.width(), artHeight / art.height());
		graphics.blit(RenderPipelines.GUI_TEXTURED, art.texture(), 0, 0, 0.0f, 0.0f, art.width(), art.height(), art.width(), art.height(), art.width(), art.height(), -1);
		pose.popMatrix();

		// Bord gauche de l'image fondu dans le fond, pour qu'aucune coupure nette ne se voie.
		int edge = Math.round(artX);
		graphics.fill(0, 0, Math.max(0, edge), height, ARGB.opaque(SHADE_COLOR));
		for (int x = 0; x < ART_EDGE_FADE; x += 2) {
			float alpha = 1.0f - x / (float) ART_EDGE_FADE;
			graphics.fill(edge + x, 0, edge + x + 2, height, ARGB.color(alpha * alpha, SHADE_COLOR));
		}
	}

	/** Où commence l'illustration : sous la partie opaque du dégradé de gauche. */
	private int artLeft() {
		return Math.max(0, shadeEnd - SHADE_FADE_WIDTH);
	}

	/** Dégradé sombre à gauche (lisibilité de la colonne) et en bas (pied de page). */
	private void extractShade(GuiGraphicsExtractor graphics) {
		int solid = shadeEnd - SHADE_FADE_WIDTH;
		graphics.fill(0, 0, solid, height, ARGB.color(SHADE_ALPHA, SHADE_COLOR));
		for (int x = solid; x < shadeEnd; x += 2) {
			float t = (x - solid) / (float) (shadeEnd - solid);
			float alpha = SHADE_ALPHA * (1.0f - t) * (1.0f - t);
			graphics.fill(x, 0, x + 2, height, ARGB.color(alpha, SHADE_COLOR));
		}
		graphics.fillGradient(0, height - 40, width, height, ARGB.color(0.0f, SHADE_COLOR), ARGB.color(0.7f, SHADE_COLOR));
	}

	/** Logo de la version, qui flotte doucement et apparaît en fondu au lancement. */
	private void extractLogo(GuiGraphicsExtractor graphics) {
		VersionArt logo = VersionArt.LOGO;
		float alpha = startupFade ? Mth.clamp(startupFadeProgress * 1.6f - 0.3f, 0.0f, 1.0f) : 1.0f;
		float floatY = LOGO_FLOAT * Mth.sin(time * LOGO_FLOAT_SPEED);
		Matrix3x2fStack pose = graphics.pose();
		pose.pushMatrix();
		pose.translate(logoX, logoY + floatY);
		pose.scale(logoWidth / (float) logo.width(), logoHeight / (float) logo.height());
		graphics.blit(RenderPipelines.GUI_TEXTURED, logo.texture(), 0, 0, 0.0f, 0.0f, logo.width(), logo.height(), logo.width(), logo.height(), logo.width(), logo.height(), ARGB.white(alpha));
		pose.popMatrix();
	}

	/** Séparateur orné : une ligne qui s'efface vers les bords, avec une gemme au centre. */
	private void extractDivider(GuiGraphicsExtractor graphics, int y) {
		int halfWidth = BUTTON_WIDTH / 2 + 6;
		for (int dx = 6; dx < halfWidth; dx += 2) {
			float alpha = 0.85f * (1.0f - dx / (float) halfWidth);
			int color = ARGB.color(alpha, DIVIDER_COLOR);
			graphics.fill(columnCenter + dx, y, columnCenter + dx + 2, y + 1, color);
			graphics.fill(columnCenter - dx - 2, y, columnCenter - dx, y + 1, color);
		}
		// Gemme en losange de 7 pixels, plus claire au centre.
		float pulse = 0.75f + 0.25f * Mth.sin(time * 2.0f);
		for (int i = -3; i <= 3; i++) {
			int half = 3 - Math.abs(i);
			graphics.fill(columnCenter - half, y + i, columnCenter + half + 1, y + i + 1, DIVIDER_GEM);
		}
		graphics.fill(columnCenter - 1, y - 1, columnCenter + 2, y + 2, ARGB.color(pulse, DIVIDER_GEM_CORE));
	}

	private void extractFooter(GuiGraphicsExtractor graphics) {
		String fracturiaVersion = FabricLoader.getInstance().getModContainer(Fracturia.MOD_ID)
			.map(mod -> mod.getMetadata().getVersion().getFriendlyString())
			.orElse("?");
		graphics.text(font, Component.translatable("menu.fracturia.version.mod", fracturiaVersion), 4, height - 22, FOOTER_COLOR);
		graphics.text(font, Component.translatable("menu.fracturia.version.minecraft", SharedConstants.getCurrentVersion().name()), 4, height - 12, FOOTER_COLOR);
	}

	private static float easeOut(float t) {
		float inverse = 1.0f - t;
		return 1.0f - inverse * inverse * inverse;
	}
}
