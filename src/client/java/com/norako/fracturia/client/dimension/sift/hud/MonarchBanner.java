package com.norako.fracturia.client.dimension.sift.hud;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.client.ui.UiSprites;
import com.norako.fracturia.registry.FracturiaDimensions;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/** L'annonce affichée quand un Monarch tombe du ciel loin d'un nid : à quelle distance, et de quel côté. */
public final class MonarchBanner {
	private static final int SHOW_TICKS = 160;
	private static final int SLIDE_TICKS = 10;
	/** Sous les barres de boss, qui peuvent être affichées en même temps. */
	private static final int TOP = 60;
	private static final int HEIGHT = 32;
	private static final int PADDING = 8;
	private static final int ICON_WIDTH = 14;
	private static final int ICON_GAP = 7;

	private static final int MINT = 0x96F0CD;
	private static final int DETAIL_COLOR = 0xE4DEFA;
	private static final int SKIN = 0x5A4C66;
	private static final int HORN = 0x2E6B5E;
	private static final int EYE = 0xF0FFFC;

	/** Les huit directions, dans le sens des aiguilles d'une montre. */
	private static final String[] DIRECTIONS = {"north", "north_east", "east", "south_east", "south", "south_west", "west", "north_west"};

	private static @Nullable Component detail;
	private static int age;

	private MonarchBanner() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(MonarchBanner::tick);
		HudElementRegistry.attachElementAfter(VanillaHudElements.BOSS_BAR, Fracturia.id("monarch_banner"),
			(graphics, deltaTracker) -> extract(graphics, deltaTracker.getGameTimeDeltaPartialTick(false)));
	}

	public static void show(BlockPos pos) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player == null || minecraft.level == null) {
			return;
		}
		age = 0;
		if (minecraft.level.dimension() == FracturiaDimensions.THE_SIFT) {
			double x = pos.getX() + 0.5 - minecraft.player.getX();
			double z = pos.getZ() + 0.5 - minecraft.player.getZ();
			int direction = Math.floorMod(Math.round((float) Mth.atan2(x, -z) / Mth.TWO_PI * DIRECTIONS.length), DIRECTIONS.length);
			detail = Component.translatable("monarch.fracturia.arrival.near", Math.round((float) Math.sqrt(x * x + z * z)), Component.translatable("direction.fracturia." + DIRECTIONS[direction]));
		} else {
			detail = Component.translatable("monarch.fracturia.arrival.far");
		}
		minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.WARDEN_ROAR, 1.4F, 0.5F));
	}

	private static void tick(Minecraft minecraft) {
		if (minecraft.level == null) {
			detail = null;
		} else if (detail != null && !minecraft.isPaused() && ++age >= SHOW_TICKS) {
			detail = null;
		}
	}

	private static void extract(GuiGraphicsExtractor graphics, float partialTick) {
		if (detail == null) {
			return;
		}
		float time = age + partialTick;
		float shown = Mth.clamp(Math.min(time, SHOW_TICKS - time) / SLIDE_TICKS, 0.0F, 1.0F);
		shown = shown * shown * (3.0F - 2.0F * shown);
		if (shown < 0.05F) {
			return;
		}
		Font font = Minecraft.getInstance().font;
		Component title = Component.translatable("monarch.fracturia.arrival");
		int width = PADDING * 2 + ICON_WIDTH + ICON_GAP + Math.max(font.width(title), font.width(detail));
		int x = (graphics.guiWidth() - width) / 2;
		int y = TOP - Math.round((1.0F - shown) * 12.0F);

		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, UiSprites.PANEL, x, y, width, HEIGHT, ARGB.white(shown));
		graphics.fill(x + 4, y + HEIGHT - 4, x + width - 4, y + HEIGHT - 3, ARGB.color(shown * 0.9F, MINT));
		extractHead(graphics, x + PADDING, y + 6, shown);
		int textX = x + PADDING + ICON_WIDTH + ICON_GAP;
		graphics.text(font, title, textX, y + 6, ARGB.color(shown, MINT), true);
		graphics.text(font, detail, textX, y + 17, ARGB.color(shown, DETAIL_COLOR), true);
	}

	/** Sa tête : un carré, une fente de lumière et deux cornes coudées. */
	private static void extractHead(GuiGraphicsExtractor graphics, int x, int y, float alpha) {
		int horn = ARGB.color(alpha, HORN);
		graphics.fill(x, y + 8, x + 3, y + 10, horn);
		graphics.fill(x, y, x + 2, y + 8, horn);
		graphics.fill(x + 11, y + 8, x + 14, y + 10, horn);
		graphics.fill(x + 12, y + 3, x + 14, y + 8, horn);
		graphics.fill(x + 3, y + 6, x + 11, y + 14, ARGB.color(alpha, SKIN));
		graphics.fill(x + 4, y + 9, x + 10, y + 11, ARGB.color(alpha, EYE));
	}
}
