package com.norako.fracturia.client.hud.toast;

import com.norako.fracturia.client.hud.HudSprites;
import com.norako.fracturia.client.screen.advancement.info.AdvancementTexts;
import com.norako.fracturia.client.ui.UiSounds;
import com.norako.fracturia.client.ui.effect.breach.Breach;
import com.norako.fracturia.client.ui.effect.dimension.DimensionEffect;
import com.norako.fracturia.client.ui.effect.dimension.DimensionEffects;
import com.norako.fracturia.client.ui.text.UiText;
import com.norako.fracturia.client.ui.theme.UiTheme;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Annonce d'un progrès accompli : une fracture se fissure en haut de l'écran, s'ouvre sur le vide
 * étoilé (ou l'ouverture propre à la dimension : pierre, magma, portail, sculk) et montre dedans l'icône du progrès, « Progrès / Objectif / Défi accompli ! », son nom et
 * sa description. Puis la fracture se referme. Elle remplace la notification de Minecraft.
 *
 * <p>Plusieurs progrès d'un coup sont annoncés l'un après l'autre ; s'il y en a beaucoup en
 * attente, chacun reste moins longtemps. L'ouverture est celle de l'écran de mort de la dimension
 * ({@link DimensionEffect#newBreach()}), dessinée dans une bande en haut de l'écran.
 */
public final class AdvancementRift {

	/** Étapes de l'animation, en secondes. */
	private static final float CRACK = 0.35f;
	private static final float OPEN = 0.40f;
	private static final float CONTENT_FADE = 0.30f;
	private static final float STAY = 4.0f;
	private static final float STAY_BUSY = 2.0f;
	private static final float CLOSE = 0.40f;
	private static final float LINE_FADE = 0.25f;

	/** Taille de la fracture (pixels d'interface). */
	private static final int MAX_WIDTH = 340;
	private static final int BAND_HEIGHT = 84;
	private static final int TOP = 2;
	private static final float HALF_OPEN = 25.0f;
	private static final int TEXT_MAX_WIDTH = 210;
	/** Une description trop longue passe sur 2 lignes ; la faille s'ouvre alors un peu plus. */
	private static final int MAX_DESCRIPTION_LINES = 2;
	private static final float EXTRA_OPEN_PER_LINE = 9.0f;

	private static final int DESCRIPTION_COLOR = 0xFFE4DEFA;
	private static final int TITLE_COLOR = 0xFFFFFFFF;

	private static final Deque<Entry> QUEUE = new ArrayDeque<>();
	/** Effet de la dimension où l'on est quand le progrès s'annonce (sa forme d'ouverture et ses sons). */
	private static DimensionEffect effect = DimensionEffects.create(UiTheme.FRACTURIA);
	private static Breach rift = effect.newBreach();
	private static @Nullable Entry current;
	private static long startMillis;
	private static boolean closeSoundPlayed;
	private static int builtWidth = -1;

	private record Entry(ItemStack icon, Component title, Component description, AdvancementType type) {
	}

	/** Lignes de la description du progrès en cours (1 ou 2), calculées à son ouverture. */
	private static List<FormattedCharSequence> descriptionLines = List.of();
	private static float halfOpen = HALF_OPEN;

	private AdvancementRift() {
	}

	/** Ajoute un progrès accompli à annoncer (appelé à la place de la notification vanilla). */
	public static void announce(AdvancementHolder holder) {
		DisplayInfo display = holder.value().display().orElse(null);
		if (display == null) {
			return;
		}
		QUEUE.add(new Entry(display.icon().create(), display.title(), display.description(), display.type()));
	}

	/** Oublie tout (déconnexion). */
	public static void clear() {
		QUEUE.clear();
		current = null;
	}

	public static void extract(GuiGraphicsExtractor graphics) {
		Minecraft minecraft = Minecraft.getInstance();
		long now = Util.getMillis();
		if (current == null) {
			current = QUEUE.poll();
			if (current == null) {
				return;
			}
			start(graphics, now);
		}

		float multiplier = (float) Math.max(0.1, minecraft.options.notificationDisplayTime().get());
		float stay = (QUEUE.size() >= 2 ? STAY_BUSY : STAY) * multiplier;
		float t = (now - startMillis) / 1000.0f;
		float openEnd = CRACK + OPEN;
		float closeStart = openEnd + stay;
		float end = closeStart + CLOSE + LINE_FADE;
		if (t >= end) {
			current = null;
			return;
		}
		if (t >= closeStart && !closeSoundPlayed) {
			closeSoundPlayed = true;
			UiSounds.play(effect.notifyCloseSound());
		}

		float length;
		float open;
		float alpha = 1.0f;
		if (t < CRACK) {
			length = ease(t / CRACK);
			open = 0.0f;
		} else if (t < openEnd) {
			length = 1.0f;
			open = halfOpen * ease((t - CRACK) / OPEN);
		} else if (t < closeStart) {
			length = 1.0f;
			// La faille respire légèrement pendant qu'elle est ouverte.
			open = halfOpen * (1.0f + 0.03f * Mth.sin((t - openEnd) * 3.0f));
		} else if (t < closeStart + CLOSE) {
			length = 1.0f;
			open = halfOpen * (1.0f - ease((t - closeStart) / CLOSE));
		} else {
			length = 1.0f;
			open = 0.0f;
			alpha = 1.0f - (t - closeStart - CLOSE) / LINE_FADE;
		}

		int width = riftWidth(graphics);
		if (width != builtWidth) {
			rift.build(width, BAND_HEIGHT);
			builtWidth = width;
		}
		int left = (graphics.guiWidth() - width) / 2;
		graphics.nextStratum();
		graphics.pose().pushMatrix();
		graphics.pose().translate(left, TOP);
		rift.extract(graphics, length, open, alpha, t);
		graphics.pose().popMatrix();

		// Le contenu apparaît une fois la faille ouverte et disparaît dès qu'elle se referme.
		float content;
		if (t < openEnd - 0.1f) {
			content = 0.0f;
		} else if (t < closeStart) {
			content = Mth.clamp((t - openEnd + 0.1f) / CONTENT_FADE, 0.0f, 1.0f);
		} else {
			content = 1.0f - Mth.clamp((t - closeStart) / (CLOSE * 0.6f), 0.0f, 1.0f);
		}
		if (content > 0.02f) {
			int centerY = TOP + Math.round(rift.centerY(width / 2));
			extractContent(graphics, minecraft.font, current, graphics.guiWidth() / 2, centerY, content);
		}
	}

	private static void start(GuiGraphicsExtractor graphics, long now) {
		startMillis = now;
		closeSoundPlayed = false;
		// L'ouverture de la dimension où l'on est, avec une nouvelle forme pour chaque progrès.
		effect = DimensionEffects.current();
		rift = effect.newBreach();
		builtWidth = riftWidth(graphics);
		rift.build(builtWidth, BAND_HEIGHT);
		if (current != null) {
			Font font = Minecraft.getInstance().font;
			List<FormattedText> parts = font.getSplitter().splitLines(current.description(), TEXT_MAX_WIDTH, Style.EMPTY);
			if (parts.size() > MAX_DESCRIPTION_LINES) {
				// Au-delà de 2 lignes : la 2e se termine par « ... ».
				descriptionLines = List.of(Language.getInstance().getVisualOrder(parts.get(0)),
					UiText.ellipsizeForced(font, parts.get(1), TEXT_MAX_WIDTH));
			} else {
				descriptionLines = font.split(current.description(), TEXT_MAX_WIDTH);
			}
			List<FormattedCharSequence> lines = descriptionLines;
			halfOpen = HALF_OPEN + (Math.max(1, lines.size()) - 1) * EXTRA_OPEN_PER_LINE;
		}
		UiSounds.play(effect.notifyOpenSound());
		if (current != null && current.type() == AdvancementType.CHALLENGE) {
			Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f));
		}
	}

	private static int riftWidth(GuiGraphicsExtractor graphics) {
		return Math.min(MAX_WIDTH, graphics.guiWidth() - 8);
	}

	/** Icône à gauche, puis « Défi accompli ! », le nom et la description (1 ou 2 lignes). */
	private static void extractContent(GuiGraphicsExtractor graphics, Font font, Entry entry, int centerX, int centerY, float alpha) {
		Component heading = Component.translatable("hud.fracturia.advancement." + entry.type().getSerializedName());
		int textWidth = Math.max(font.width(heading), font.width(entry.title()));
		for (FormattedCharSequence line : descriptionLines) {
			textWidth = Math.max(textWidth, font.width(line));
		}
		textWidth = Math.min(TEXT_MAX_WIDTH, textWidth);
		int blockWidth = 20 + 4 + textWidth;
		int x = centerX - blockWidth / 2;
		int lineCount = 2 + descriptionLines.size();
		int top = centerY - (lineCount * 11 - 2) / 2;

		// Halo de la couleur du type derrière l'icône.
		int typeColor = AdvancementTexts.typeColor(entry.type());
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HudSprites.GLOW,
			x - 10, centerY - 20, 40, 40, ARGB.color(0.45f * alpha, typeColor));
		if (alpha > 0.5f) {
			graphics.fakeItem(entry.icon(), x + 2, centerY - 8);
		}

		int tx = x + 24;
		graphics.text(font, heading, tx, top, ARGB.color(alpha, typeColor), true);
		graphics.text(font, UiText.ellipsize(font, entry.title(), textWidth), tx, top + 11, ARGB.color(alpha, TITLE_COLOR), true);
		int y = top + 22;
		for (FormattedCharSequence line : descriptionLines) {
			graphics.text(font, line, tx, y, ARGB.color(alpha * 0.9f, DESCRIPTION_COLOR), true);
			y += 11;
		}
	}

	private static float ease(float x) {
		float c = Mth.clamp(x, 0.0f, 1.0f);
		return 1.0f - (1.0f - c) * (1.0f - c) * (1.0f - c);
	}
}
