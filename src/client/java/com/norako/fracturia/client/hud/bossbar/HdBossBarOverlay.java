package com.norako.fracturia.client.hud.bossbar;

import com.norako.fracturia.client.mixin.hud.BossHealthOverlayAccessor;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jspecify.annotations.Nullable;

/**
 * Affiche toutes les barres de boss, HD et vanilla, empilées comme en vanilla.
 * Une barre peut aussi se placer à droite d'une autre, sur la même ligne.
 *
 * <p>Les barres HD ont leur hauteur propre (ornements compris) ; les barres vanilla gardent leur
 * dessin d'origine. Une barre HD retirée reste affichée le temps de s'effacer.
 */
public final class HdBossBarOverlay {
	/** Position du nom de la première barre, comme en vanilla. */
	private static final int FIRST_TOP = 3;
	/** Hauteur d'une barre vanilla avec son nom et l'espace qui suit. */
	private static final int VANILLA_SLOT = 19;
	/** Espace sous une barre HD. */
	private static final int HD_GAP = 4;
	/** Espace entre deux barres HD côte à côte. */
	private static final int BESIDE_GAP = 4;
	/** Décalage entre le haut du nom et la barre vanilla. */
	private static final int VANILLA_NAME_OFFSET = 9;
	private static final int VANILLA_BAR_HALF_WIDTH = 91;

	private static final Map<UUID, BossBarAnimation> ANIMATIONS = new LinkedHashMap<>();
	private static long lastMillis = -1L;

	private HdBossBarOverlay() {
	}

	/**
	 * Dessine les barres si au moins une barre HD est concernée.
	 *
	 * @return {@code true} si le dessin vanilla doit être annulé
	 */
	public static boolean extract(BossHealthOverlayAccessor overlay, GuiGraphicsExtractor graphics) {
		Map<UUID, LerpingBossEvent> events = overlay.fracturia$getEvents();
		float dt = frameSeconds();
		updateAnimations(events, dt);
		if (ANIMATIONS.isEmpty()) {
			return false;
		}

		graphics.nextStratum();
		ProfilerFiller profiler = Profiler.get();
		profiler.push("bossHealth");

		Font font = Minecraft.getInstance().font;
		int centerX = graphics.guiWidth() / 2;
		int limit = graphics.guiHeight() / 3;
		int top = FIRST_TOP;

		for (LerpingBossEvent event : events.values()) {
			if (top + VANILLA_NAME_OFFSET >= limit) {
				break;
			}
			BossBarAnimation animation = ANIMATIONS.get(event.getId());
			if (animation != null) {
				top += extractRow(graphics, font, top, animation);
			} else {
				int barY = top + VANILLA_NAME_OFFSET;
				overlay.fracturia$extractVanillaBar(graphics, centerX - VANILLA_BAR_HALF_WIDTH, barY, event);
				Component name = event.getName();
				graphics.text(font, name, centerX - font.width(name) / 2, top, -1);
				top += VANILLA_SLOT;
			}
		}

		// Barres retirées en train de s'effacer.
		for (BossBarAnimation animation : ANIMATIONS.values()) {
			if (animation.isRemoving() && top + VANILLA_NAME_OFFSET < limit) {
				top += extractRow(graphics, font, top, animation);
			}
		}

		profiler.pop();
		return true;
	}

	/**
	 * Dessine une barre HD, avec à sa droite celle qui l'accompagne s'il y en a une.
	 *
	 * @return hauteur de la ligne, ou 0 si cette barre est déjà dessinée à côté d'une autre
	 */
	private static int extractRow(GuiGraphicsExtractor graphics, Font font, int top, BossBarAnimation animation) {
		if (isShownBeside(graphics, animation)) {
			return 0;
		}
		int height = HdBossBarRenderer.height(animation, font);
		int centerX = graphics.guiWidth() / 2;
		BossBarAnimation companion = companion(animation);
		if (companion != null && fits(graphics, animation, companion)) {
			// La première glisse vers la gauche pendant que la deuxième apparaît
			float shown = companion.appear() * companion.appear() * (3.0f - 2.0f * companion.appear());
			float shift = (companion.style().displayedWidth() + BESIDE_GAP) / 2.0f * shown;
			float apart = (animation.style().displayedWidth() + companion.style().displayedWidth()) / 2.0f + BESIDE_GAP;
			centerX = Math.round(centerX - shift);
			int below = height - HdBossBarRenderer.height(companion, font);
			HdBossBarRenderer.extract(graphics, font, Math.round(centerX + apart), top + below, companion);
		}
		HdBossBarRenderer.extract(graphics, font, centerX, top, animation);
		return height + HD_GAP;
	}

	private static boolean isShownBeside(GuiGraphicsExtractor graphics, BossBarAnimation animation) {
		if (animation.style().beside() == null) {
			return false;
		}
		for (BossBarAnimation main : ANIMATIONS.values()) {
			if (main.style() == animation.style().beside() && companion(main) == animation && fits(graphics, main, animation)) {
				return true;
			}
		}
		return false;
	}

	/** La barre qui se place à droite de celle-ci. S'il y en a plusieurs, la plus récente. */
	private static @Nullable BossBarAnimation companion(BossBarAnimation main) {
		BossBarAnimation found = null;
		for (BossBarAnimation animation : ANIMATIONS.values()) {
			if (animation.style().beside() == main.style()) {
				found = animation;
			}
		}
		return found;
	}

	private static boolean fits(GuiGraphicsExtractor graphics, BossBarAnimation main, BossBarAnimation companion) {
		return main.style().displayedWidth() + BESIDE_GAP + companion.style().displayedWidth() <= graphics.guiWidth();
	}

	/** Oublie toutes les animations (déconnexion). */
	public static void clear() {
		ANIMATIONS.clear();
		lastMillis = -1L;
	}

	private static void updateAnimations(Map<UUID, LerpingBossEvent> events, float dt) {
		for (LerpingBossEvent event : events.values()) {
			HdBossBarStyle style = HdBossBarStyles.get(BossBarStyles.get(event.getId()));
			BossBarAnimation animation = ANIMATIONS.get(event.getId());
			if (style == null) {
				if (animation != null) {
					ANIMATIONS.remove(event.getId());
				}
				continue;
			}
			if (animation == null || animation.isRemoving() || animation.style() != style) {
				animation = new BossBarAnimation(style, event.getName(), event.getProgress());
				ANIMATIONS.put(event.getId(), animation);
			}
			animation.setName(event.getName());
			animation.tick(dt, event.getProgress());
			animation.tickGauge(dt, BossBarStyles.gauge(event.getId()));
		}

		Iterator<Map.Entry<UUID, BossBarAnimation>> it = ANIMATIONS.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<UUID, BossBarAnimation> entry = it.next();
			if (events.containsKey(entry.getKey())) {
				continue;
			}
			BossBarAnimation animation = entry.getValue();
			animation.startRemoving();
			animation.tick(dt, animation.shown());
			if (animation.isGone()) {
				BossBarStyles.remove(entry.getKey());
				it.remove();
			}
		}
	}

	private static float frameSeconds() {
		long now = Util.getMillis();
		float dt = lastMillis < 0L ? 0.0f : (now - lastMillis) / 1000.0f;
		lastMillis = now;
		return Math.min(Math.max(dt, 0.0f), 0.1f);
	}
}
