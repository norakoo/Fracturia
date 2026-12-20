package com.norako.fracturia.client.death;

import com.norako.fracturia.client.ui.UiAnimation;
import com.norako.fracturia.client.ui.UiSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2fStack;
import org.jspecify.annotations.Nullable;

/**
 * Écran de mort de Fracturia. À la mort, l'écran se fissure depuis son centre et la fissure s'ouvre
 * en une faille ({@link DeathRift}) ; le titre, la cause de la mort, le score et les boutons sont
 * dans la faille. En cliquant sur Réapparaître, l'interface s'efface, on plonge dans la faille,
 * on traverse l'espace ({@link WarpStars}), puis un flash violet ({@link RespawnFlash}) remplit
 * l'écran et s'efface sur le joueur réapparu.
 *
 * <p>Remplace l'écran de mort de Minecraft (voir GuiSetScreenMixin) avec le même comportement : les
 * boutons ne répondent qu'au bout d'une seconde, « Menu principal » demande confirmation hors
 * Hardcore (la question s'affiche dans la faille), et en Hardcore le premier bouton passe en spectateur.
 */
public final class FracturiaDeathScreen extends Screen {
	private static final float CRACK_DURATION = 0.5f;
	private static final float OPEN_DURATION = 0.45f;
	private static final float CONTENT_FADE = 0.35f;
	/** Après le clic sur Réapparaître : l'interface s'efface... */
	private static final float UI_FADE = 0.25f;
	/** ... on plonge dans la faille (zoom de plus en plus rapide)... */
	private static final float ZOOM_DURATION = 0.9f;
	private static final float ZOOM_MAX = 16.0f;
	/** ... puis on file dans l'espace avant le flash. */
	private static final float SPACE_DURATION = 1.1f;
	/** Demi-hauteur de la faille ouverte au milieu de l'écran, en part de la hauteur de l'écran (bornée). */
	private static final float RIFT_HALF_RATIO = 0.2f;
	private static final float RIFT_HALF_MIN = 60.0f;
	private static final float RIFT_HALF_MAX = 120.0f;
	private static final int BUTTON_WIDTH = 98;
	private static final int BUTTON_HEIGHT = 20;
	/** Comme Minecraft : les boutons ne répondent qu'au bout d'une seconde, pour ne pas cliquer par erreur. */
	private static final int BUTTON_DELAY_TICKS = 20;

	private static final int TITLE_COLOR = 0xE6E1F5;
	private static final int HARDCORE_TITLE_COLOR = 0xFF6B6B;
	private static final int CAUSE_COLOR = 0xC9C2E0;
	private static final int SCORE_COLOR = 0x9C95BA;
	private static final int QUESTION_COLOR = 0xF3D68A;
	private static final Component QUIT_QUESTION = Component.translatable("deathScreen.quit.confirm");
	private static final int TINT_TOP = 0x12041F;
	private static final int TINT_BOTTOM = 0x2A0838;
	private static final int SPACE_TOP = 0x05020C;
	private static final int SPACE_BOTTOM = 0x150828;

	private static final SoundEvent CRACK_SOUND = UiSounds.event("ui.firmament.fracture_crack");
	private static final SoundEvent OPEN_SOUND = UiSounds.event("ui.firmament.fracture_enter");
	private static final SoundEvent DIVE_SOUND = UiSounds.event("ui.firmament.fracture_enter");
	private static final SoundEvent FLASH_SOUND = UiSounds.event("ui.firmament.fracture_exit");

	private final @Nullable Component causeOfDeath;
	private final boolean hardcore;
	private final LocalPlayer player;
	private final Component deathScore;
	private final DeathRift rift = new DeathRift();
	private final WarpStars stars = new WarpStars();
	private final UiAnimation.FrameClock clock = new UiAnimation.FrameClock();

	private @Nullable Button respawnButton;
	private @Nullable Button titleButton;
	private int delayTicker;
	/** Vrai quand la faille demande de confirmer le retour au menu principal. */
	private boolean confirmingQuit;
	private float time;
	private boolean openSoundPlayed;
	/** Instant (dans {@link #time}) du clic sur Réapparaître, ou négatif. */
	private float respawnStart = -1.0f;
	private boolean diveSoundPlayed;
	private boolean flashStarted;
	private boolean respawnSent;

	public FracturiaDeathScreen(@Nullable Component causeOfDeath, boolean hardcore, LocalPlayer player) {
		super(Component.translatable(hardcore ? "deathScreen.title.hardcore" : "deathScreen.title"));
		this.causeOfDeath = causeOfDeath;
		this.hardcore = hardcore;
		this.player = player;
		Component score = Component.literal(Integer.toString(player.getScore())).withStyle(ChatFormatting.YELLOW);
		this.deathScore = Component.translatable("deathScreen.score.value", score);
		UiSounds.play(CRACK_SOUND);
	}

	@Override
	protected void init() {
		rift.build(width, height);
		int buttonsY = Math.round(rift.centerY(width / 2)) + 18;
		Component respawn = Component.translatable(hardcore ? "deathScreen.spectate" : "deathScreen.respawn");
		respawnButton = addRenderableWidget(Button.builder(respawn, button -> startRespawn())
			.bounds(width / 2 - BUTTON_WIDTH - 2, buttonsY, BUTTON_WIDTH, BUTTON_HEIGHT).build());
		titleButton = addRenderableWidget(Button.builder(Component.translatable("deathScreen.titleScreen"),
				button -> onTitleButton())
			.bounds(width / 2 + 2, buttonsY, BUTTON_WIDTH, BUTTON_HEIGHT).build());
		updateButtons();
	}

	/** Bouton Réapparaître : plongée dans la faille, traversée de l'espace, flash, puis réapparition. */
	private void startRespawn() {
		if (respawnStart < 0.0f) {
			respawnStart = time;
			updateButtons();
		}
	}

	/** Bouton Menu principal : demande d'abord confirmation (dans la faille), sauf en Hardcore. */
	private void onTitleButton() {
		if (confirmingQuit) {
			exitToTitleScreen();
		} else {
			minecraft.getReportingContext().draftReportHandled(minecraft, this, this::handleExitToTitleScreen, true);
		}
	}

	private void handleExitToTitleScreen() {
		if (hardcore) {
			exitToTitleScreen();
			return;
		}
		// Comme l'écran de confirmation de Minecraft : la question, puis « Ressusciter » ou « Menu principal »,
		// avec de nouveau une seconde avant que les boutons répondent.
		confirmingQuit = true;
		delayTicker = 0;
		updateButtons();
	}

	private void exitToTitleScreen() {
		if (minecraft.level != null) {
			minecraft.level.disconnect(ClientLevel.DEFAULT_QUIT_MESSAGE);
		}
		minecraft.disconnectWithSavingScreen();
		minecraft.gui.setScreen(new TitleScreen());
	}

	@Override
	public void tick() {
		super.tick();
		delayTicker++;
		updateButtons();
		if (minecraft.player != player) {
			// Réapparu (par notre bouton ou depuis l'écran de confirmation) : le flash s'efface tout seul sur le jeu.
			minecraft.gui.setScreen(null);
		}
	}

	private void updateButtons() {
		boolean usable = delayTicker >= BUTTON_DELAY_TICKS && respawnStart < 0.0f && contentAlpha() > 0.5f;
		if (respawnButton != null && titleButton != null) {
			respawnButton.active = usable;
			titleButton.active = usable;
		}
	}

	/** Avancement des phases, une fois par image. */
	private void advance() {
		float dt = clock.tick();
		time += dt;
		if (!openSoundPlayed && time >= CRACK_DURATION) {
			openSoundPlayed = true;
			UiSounds.play(OPEN_SOUND);
		}
		if (respawnStart < 0.0f) {
			return;
		}
		if (!diveSoundPlayed && sinceRespawn() >= UI_FADE) {
			diveSoundPlayed = true;
			UiSounds.play(DIVE_SOUND);
		}
		float space = spaceProgress();
		if (zoomProgress() > 0.7f) {
			// Les étoiles accélèrent pendant la traversée.
			stars.tick(dt, 1.0f + 2.5f * space);
		}
		if (!flashStarted && space >= 0.8f) {
			flashStarted = true;
			UiSounds.play(FLASH_SOUND);
			RespawnFlash.start(player, 0.5f);
		}
		if (!respawnSent && space >= 1.0f) {
			respawnSent = true;
			player.respawn();
		}
	}

	private float sinceRespawn() {
		return respawnStart < 0.0f ? -1.0f : time - respawnStart;
	}

	/** Plongée dans la faille, de 0 à 1 (après l'effacement de l'interface). */
	private float zoomProgress() {
		return respawnStart < 0.0f ? 0.0f : Mth.clamp((sinceRespawn() - UI_FADE) / ZOOM_DURATION, 0.0f, 1.0f);
	}

	/** Traversée de l'espace, de 0 à 1 (après la plongée). */
	private float spaceProgress() {
		return respawnStart < 0.0f ? 0.0f : Mth.clamp((sinceRespawn() - UI_FADE - ZOOM_DURATION) / SPACE_DURATION, 0.0f, 1.0f);
	}

	/** Opacité des textes et boutons : ils apparaissent quand la faille est ouverte, s'effacent au clic sur Réapparaître. */
	private float contentAlpha() {
		float in = Mth.clamp((time - CRACK_DURATION - OPEN_DURATION * 0.6f) / CONTENT_FADE, 0.0f, 1.0f);
		if (respawnStart >= 0.0f) {
			in = Math.min(in, 1.0f - Mth.clamp(sinceRespawn() / UI_FADE, 0.0f, 1.0f));
		}
		return in;
	}

	/** Ouverture de la faille, de 0 (fissure) à 1 (grande ouverte). */
	private float openness() {
		return smooth(Mth.clamp((time - CRACK_DURATION) / OPEN_DURATION, 0.0f, 1.0f));
	}

	private float riftHalfHeight() {
		return Mth.clamp(height * RIFT_HALF_RATIO, RIFT_HALF_MIN, RIFT_HALF_MAX);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
		advance();
		float growth = smooth(Mth.clamp(time / CRACK_DURATION, 0.0f, 1.0f));
		// Le monde s'assombrit autour de la faille.
		float tint = growth;
		graphics.fillGradient(0, 0, width, height, ARGB.color(0.55f * tint, TINT_TOP), ARGB.color(0.75f * tint, TINT_BOTTOM));

		float shake = time < CRACK_DURATION + OPEN_DURATION ? Mth.sin(time * 70.0f) * 1.4f * Mth.clamp(time / CRACK_DURATION, 0.0f, 1.0f)
			* (1.0f - Mth.clamp((time - CRACK_DURATION) / OPEN_DURATION, 0.0f, 1.0f)) : 0.0f;
		// Plongée : la faille grossit autour de son centre, de plus en plus vite, jusqu'à remplir l'écran.
		float zoom = zoomProgress();
		float scale = 1.0f + (ZOOM_MAX - 1.0f) * zoom * zoom * zoom;
		float centerX = width / 2.0f;
		float centerY = rift.centerY(width / 2);
		Matrix3x2fStack pose = graphics.pose();
		pose.pushMatrix();
		pose.translate(centerX + shake, centerY);
		pose.scale(scale, scale);
		pose.translate(-centerX, -centerY);
		rift.extract(graphics, growth, riftHalfHeight() * openness(), 1.0f, time);
		pose.popMatrix();

		// L'espace : le vide remplit l'écran à la fin de la plongée, et les étoiles filent.
		float space = Math.max(Mth.clamp((zoom - 0.7f) / 0.3f, 0.0f, 1.0f), spaceProgress() > 0.0f ? 1.0f : 0.0f);
		if (space > 0.0f) {
			graphics.fillGradient(0, 0, width, height, ARGB.color(space, SPACE_TOP), ARGB.color(space, SPACE_BOTTOM));
			stars.extract(graphics, width, height, space, 0.02f + 0.08f * spaceProgress());
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
		float content = contentAlpha();
		if (respawnButton != null && titleButton != null) {
			respawnButton.visible = content > 0.02f;
			titleButton.visible = content > 0.02f;
			respawnButton.setAlpha(content);
			titleButton.setAlpha(content);
		}
		super.extractRenderState(graphics, mouseX, mouseY, a);
		if (content > 0.05f) {
			extractTexts(graphics, content);
		}
	}

	private void extractTexts(GuiGraphicsExtractor graphics, float alpha) {
		int center = width / 2;
		int cy = Math.round(rift.centerY(center));
		Matrix3x2fStack pose = graphics.pose();
		pose.pushMatrix();
		pose.translate(center, cy - 44);
		pose.scale(2.0f, 2.0f);
		graphics.centeredText(font, title, 0, 0, ARGB.color(alpha, hardcore ? HARDCORE_TITLE_COLOR : TITLE_COLOR));
		pose.popMatrix();
		if (confirmingQuit) {
			graphics.centeredText(font, QUIT_QUESTION, center, cy - 10, ARGB.color(alpha, QUESTION_COLOR));
			return;
		}
		if (causeOfDeath != null) {
			graphics.centeredText(font, causeOfDeath, center, cy - 16, ARGB.color(alpha, CAUSE_COLOR));
		}
		graphics.centeredText(font, deathScore, center, cy - 2, ARGB.color(alpha, SCORE_COLOR));
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean isAllowedInPortal() {
		return true;
	}

	private static float smooth(float t) {
		return t * t * (3.0f - 2.0f * t);
	}
}
