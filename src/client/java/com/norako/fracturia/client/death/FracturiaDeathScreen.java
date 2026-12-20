package com.norako.fracturia.client.death;

import com.norako.fracturia.client.ui.UiAnimation;
import com.norako.fracturia.client.ui.UiSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2fStack;
import org.jspecify.annotations.Nullable;

/**
 * Écran de mort de Fracturia. À la mort, l'écran se fissure depuis son centre et la fissure s'ouvre
 * en une faille ({@link DeathRift}) ; le titre, la cause de la mort, le score et les boutons sont
 * dans la faille. En réapparaissant, la faille se referme, un flash violet ({@link RespawnFlash})
 * remplit l'écran, et il s'efface sur le joueur réapparu.
 *
 * <p>Remplace l'écran de mort de Minecraft (voir GuiSetScreenMixin) avec le même comportement : les
 * boutons ne répondent qu'au bout d'une seconde, « Menu principal » demande confirmation hors
 * Hardcore, et en Hardcore le premier bouton passe en spectateur.
 */
public final class FracturiaDeathScreen extends Screen {
	private static final float CRACK_DURATION = 0.5f;
	private static final float OPEN_DURATION = 0.45f;
	private static final float CONTENT_FADE = 0.35f;
	private static final float CLOSE_DURATION = 0.4f;
	/** Demi-hauteur de la faille ouverte au milieu de l'écran : de quoi y loger textes et boutons. */
	private static final float RIFT_HALF_HEIGHT = 52.0f;
	private static final int BUTTON_WIDTH = 98;
	private static final int BUTTON_HEIGHT = 20;
	/** Comme Minecraft : les boutons ne répondent qu'au bout d'une seconde, pour ne pas cliquer par erreur. */
	private static final int BUTTON_DELAY_TICKS = 20;

	private static final int TITLE_COLOR = 0xE6E1F5;
	private static final int HARDCORE_TITLE_COLOR = 0xFF6B6B;
	private static final int CAUSE_COLOR = 0xC9C2E0;
	private static final int SCORE_COLOR = 0x9C95BA;
	private static final int TINT_TOP = 0x12041F;
	private static final int TINT_BOTTOM = 0x2A0838;

	private static final SoundEvent CRACK_SOUND = UiSounds.event("ui.firmament.fracture_crack");
	private static final SoundEvent OPEN_SOUND = UiSounds.event("ui.firmament.fracture_enter");
	private static final SoundEvent CLOSE_SOUND = UiSounds.event("ui.firmament.fracture_exit");

	private final @Nullable Component causeOfDeath;
	private final boolean hardcore;
	private final LocalPlayer player;
	private final Component deathScore;
	private final DeathRift rift = new DeathRift();
	private final UiAnimation.FrameClock clock = new UiAnimation.FrameClock();

	private @Nullable Button respawnButton;
	private @Nullable Button titleButton;
	private int delayTicker;
	private float time;
	private boolean openSoundPlayed;
	/** Instant (dans {@link #time}) où la faille a commencé à se refermer, ou négatif. */
	private float closeStart = -1.0f;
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
		int buttonsY = Math.round(rift.centerY(width / 2)) + 16;
		Component respawn = Component.translatable(hardcore ? "deathScreen.spectate" : "deathScreen.respawn");
		respawnButton = addRenderableWidget(Button.builder(respawn, button -> startRespawn())
			.bounds(width / 2 - BUTTON_WIDTH - 2, buttonsY, BUTTON_WIDTH, BUTTON_HEIGHT).build());
		titleButton = addRenderableWidget(Button.builder(Component.translatable("deathScreen.titleScreen"),
				button -> minecraft.getReportingContext().draftReportHandled(minecraft, this, this::handleExitToTitleScreen, true))
			.bounds(width / 2 + 2, buttonsY, BUTTON_WIDTH, BUTTON_HEIGHT).build());
		updateButtons();
	}

	/** Bouton Réapparaître : la faille se referme, puis on demande la réapparition au serveur. */
	private void startRespawn() {
		if (closeStart < 0.0f) {
			closeStart = time;
			UiSounds.play(CLOSE_SOUND);
			updateButtons();
		}
	}

	private void handleExitToTitleScreen() {
		if (hardcore) {
			exitToTitleScreen();
			return;
		}
		ConfirmScreen confirm = new DeathScreen.TitleConfirmScreen(result -> {
			if (result) {
				exitToTitleScreen();
			} else {
				player.respawn();
				minecraft.gui.setScreen(null);
			}
		}, Component.translatable("deathScreen.quit.confirm"), CommonComponents.EMPTY,
			Component.translatable("deathScreen.titleScreen"), Component.translatable("deathScreen.respawn"));
		minecraft.gui.setScreen(confirm);
		confirm.setDelay(BUTTON_DELAY_TICKS);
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
		boolean usable = delayTicker >= BUTTON_DELAY_TICKS && closeStart < 0.0f && contentAlpha() > 0.5f;
		if (respawnButton != null && titleButton != null) {
			respawnButton.active = usable;
			titleButton.active = usable;
		}
	}

	/** Avancement des phases, une fois par image. */
	private void advance() {
		time += clock.tick();
		if (!openSoundPlayed && time >= CRACK_DURATION) {
			openSoundPlayed = true;
			UiSounds.play(OPEN_SOUND);
		}
		if (closeStart >= 0.0f && !flashStarted && time - closeStart >= CLOSE_DURATION * 0.7f) {
			flashStarted = true;
			RespawnFlash.start(player, rift.centerY(width / 2) / height);
		}
		if (closeStart >= 0.0f && !respawnSent && time - closeStart >= CLOSE_DURATION) {
			respawnSent = true;
			player.respawn();
		}
	}

	/** Opacité des textes et boutons : ils apparaissent quand la faille est ouverte, partent quand elle se referme. */
	private float contentAlpha() {
		float in = Mth.clamp((time - CRACK_DURATION - OPEN_DURATION * 0.6f) / CONTENT_FADE, 0.0f, 1.0f);
		if (closeStart >= 0.0f) {
			in = Math.min(in, 1.0f - Mth.clamp((time - closeStart) / (CLOSE_DURATION * 0.5f), 0.0f, 1.0f));
		}
		return in;
	}

	/** Ouverture de la faille, de 0 (fissure) à 1 (grande ouverte). */
	private float openness() {
		float open = smooth(Mth.clamp((time - CRACK_DURATION) / OPEN_DURATION, 0.0f, 1.0f));
		if (closeStart >= 0.0f) {
			float close = Mth.clamp((time - closeStart) / CLOSE_DURATION, 0.0f, 1.0f);
			open = Math.min(open, 1.0f - close * close);
		}
		return open;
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
		float riftAlpha = respawnSent ? 0.0f : 1.0f;
		Matrix3x2fStack pose = graphics.pose();
		pose.pushMatrix();
		pose.translate(shake, 0.0f);
		rift.extract(graphics, growth, RIFT_HALF_HEIGHT * openness(), riftAlpha, time);
		pose.popMatrix();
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
		pose.translate(center, cy - 38);
		pose.scale(2.0f, 2.0f);
		graphics.centeredText(font, title, 0, 0, ARGB.color(alpha, hardcore ? HARDCORE_TITLE_COLOR : TITLE_COLOR));
		pose.popMatrix();
		if (causeOfDeath != null) {
			graphics.centeredText(font, causeOfDeath, center, cy - 12, ARGB.color(alpha, CAUSE_COLOR));
		}
		graphics.centeredText(font, deathScore, center, cy + 1, ARGB.color(alpha, SCORE_COLOR));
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
