package com.norako.fracturia.client.dimension.sift.hud;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.client.ui.UiSprites;
import com.norako.fracturia.dimension.sift.tide.SiftTide;
import com.norako.fracturia.registry.FracturiaDimensions;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * Petite annonce en haut de l'écran quand une nouvelle marée commence dans le Sift :
 * son nom et son effet sur les âmes.
 */
public final class TideBanner {
	private static final Identifier SHEET = Fracturia.id("textures/gui/sift/soul_lantern.png");
	private static final int SHEET_SIZE = 64;
	private static final int SOUL_U = 48;
	private static final int SOUL_WIDTH = 4;
	private static final int SOUL_HEIGHT = 6;
	/** Les âmes de l'icône sont dessinées deux fois plus grandes. */
	private static final int ICON_SCALE = 2;
	private static final int ICON_WIDTH = 20;

	private static final int SHOW_TICKS = 110;
	private static final int SLIDE_TICKS = 10;
	private static final int TOP = 5;
	private static final int HEIGHT = 30;
	private static final int PADDING = 8;
	private static final int DETAIL_COLOR = 0xE4DEFA;

	private static @Nullable SiftTide tide;
	private static int age = SHOW_TICKS;

	private TideBanner() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(TideBanner::tick);
		HudElementRegistry.attachElementAfter(VanillaHudElements.BOSS_BAR, Fracturia.id("tide_banner"),
			(graphics, deltaTracker) -> extract(graphics, deltaTracker.getGameTimeDeltaPartialTick(false)));
	}

	private static void tick(Minecraft minecraft) {
		if (minecraft.isPaused()) {
			return;
		}
		if (minecraft.level == null || minecraft.level.dimension() != FracturiaDimensions.THE_SIFT) {
			tide = null;
			age = SHOW_TICKS;
			return;
		}
		SiftTide current = SiftTide.current(minecraft.level);
		if (tide != null && tide != current) {
			age = 0;
			minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_RESONATE, 0.8F, 1.0F));
		} else if (age < SHOW_TICKS) {
			age++;
		}
		tide = current;
	}

	private static void extract(GuiGraphicsExtractor graphics, float partialTick) {
		if (tide == null || age >= SHOW_TICKS) {
			return;
		}
		float time = age + partialTick;
		float shown = Mth.clamp(Math.min(time, SHOW_TICKS - time) / SLIDE_TICKS, 0.0F, 1.0F);
		shown = shown * shown * (3.0F - 2.0F * shown);
		if (shown < 0.05F) {
			return;
		}
		Font font = Minecraft.getInstance().font;
		Component name = Component.translatable("tide.fracturia." + tide.id());
		Component detail = Component.translatable("tide.fracturia." + tide.id() + ".souls");
		int textWidth = Math.max(font.width(name), font.width(detail));
		int width = PADDING * 2 + ICON_WIDTH + 6 + textWidth;
		int x = (graphics.guiWidth() - width) / 2;
		int y = TOP - Math.round((1.0F - shown) * 12.0F);
		int color = color(tide);

		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, UiSprites.PANEL, x, y, width, HEIGHT, ARGB.white(shown));
		graphics.fill(x + 4, y + HEIGHT - 4, x + width - 4, y + HEIGHT - 3, ARGB.color(shown * 0.9F, color));
		extractIcon(graphics, x + PADDING, y + 8, shown);
		int textX = x + PADDING + ICON_WIDTH + 6;
		graphics.text(font, name, textX, y + 5, ARGB.color(shown, color), true);
		graphics.text(font, detail, textX, y + 15, ARGB.color(shown, DETAIL_COLOR), true);
	}

	/** Une âme pendant le Flux, deux pendant la Prospérité, une demie pendant l'Endurance. */
	private static void extractIcon(GuiGraphicsExtractor graphics, int x, int y, float alpha) {
		switch (tide) {
			case FLUX -> extractSoul(graphics, x + 6, y, SOUL_WIDTH, alpha);
			case PROSPERITY -> {
				extractSoul(graphics, x, y, SOUL_WIDTH, alpha);
				extractSoul(graphics, x + 11, y, SOUL_WIDTH, alpha);
			}
			case ENDURANCE -> {
				extractSoul(graphics, x + 6, y, SOUL_WIDTH, alpha * 0.25F);
				extractSoul(graphics, x + 6, y, SOUL_WIDTH / 2, alpha);
			}
		}
	}

	private static void extractSoul(GuiGraphicsExtractor graphics, int x, int y, int columns, float alpha) {
		graphics.blit(RenderPipelines.GUI_TEXTURED, SHEET, x, y, SOUL_U, 0.0F, columns * ICON_SCALE, SOUL_HEIGHT * ICON_SCALE,
			columns, SOUL_HEIGHT, SHEET_SIZE, SHEET_SIZE, ARGB.white(alpha));
	}

	private static int color(SiftTide tide) {
		return switch (tide) {
			case FLUX -> 0x8BE0EC;
			case PROSPERITY -> 0xFFB37A;
			case ENDURANCE -> 0xC58BFF;
		};
	}
}
