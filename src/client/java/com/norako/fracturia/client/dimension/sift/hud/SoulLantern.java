package com.norako.fracturia.client.dimension.sift.hud;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.dimension.sift.soul.SoulReserve;
import com.norako.fracturia.dimension.sift.soul.Souls;
import com.norako.fracturia.registry.FracturiaDimensions;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

/**
 * La lanterne à âmes, à gauche de la barre d'objets. Visible seulement dans le Sift.
 * Les flammes montent avec le nombre d'âmes, et de petites âmes flottent dedans.
 */
public final class SoulLantern {
	private static final Identifier LANTERN = Fracturia.id("textures/gui/sift/soul_lantern.png");
	private static final int LANTERN_SHEET = 64;
	private static final int WIDTH = 26;
	private static final int HEIGHT = 35;
	/** Une colonne par image de l'animation, une ligne par pixel de hauteur des flammes. */
	private static final Identifier FLAMES = Fracturia.id("textures/gui/sift/soul_lantern_flames.png");
	private static final int FLAMES_SHEET_WIDTH = 64;
	private static final int FLAMES_SHEET_HEIGHT = 512;
	private static final int FLAME_FRAMES = 4;
	private static final int FLAME_FRAME_TICKS = 4;

	private static final int GLASS_X = 6;
	private static final int GLASS_Y = 11;
	private static final int GLASS_WIDTH = 14;
	private static final int GLASS_HEIGHT = 19;
	private static final int SOUL_WIDTH = 4;
	private static final int SOUL_HEIGHT = 6;
	/** Les petites âmes flottent sur deux colonnes, pour ne jamais se chevaucher. */
	private static final int[] SOUL_COLUMNS = {1, 8};

	/** Entre la lanterne et la barre d'objets : la place de la main secondaire. */
	private static final int HOTBAR_HALF_WIDTH = 91;
	private static final int OFFHAND_SPACE = 34;
	private static final int TEXT_SPACE = 10;

	private static final int TEXT_COLOR = 0xFF8BE0EC;
	private static final int EMPTY_COLOR = 0xFF6C7F95;
	private static final int SPARK_COLOR = 0x70DCE8;
	private static final float EASING = 0.25F;
	private static final int FLASH_TICKS = 8;

	private static float fill;
	private static float previousFill;
	private static int souls;
	private static int flash;
	private static int age;
	private static boolean visible;

	private SoulLantern() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(SoulLantern::tick);
		HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, Fracturia.id("soul_lantern"),
			(graphics, deltaTracker) -> extract(graphics, deltaTracker.getGameTimeDeltaPartialTick(false)));
	}

	private static void tick(Minecraft minecraft) {
		if (minecraft.isPaused()) {
			return;
		}
		LocalPlayer player = minecraft.player;
		boolean shown = player != null && !player.isSpectator() && player.level().dimension() == FracturiaDimensions.THE_SIFT;
		if (!shown) {
			visible = false;
			return;
		}
		SoulReserve reserve = Souls.get(player);
		if (!visible) {
			// En arrivant dans le Sift, la lanterne est tout de suite au bon niveau.
			visible = true;
			fill = reserve.fill();
			souls = reserve.souls();
			flash = 0;
		}
		if (reserve.souls() > souls) {
			flash = FLASH_TICKS;
		} else if (flash > 0) {
			flash--;
		}
		souls = reserve.souls();
		previousFill = fill;
		fill += (reserve.fill() - fill) * EASING;
		if (Math.abs(reserve.fill() - fill) < 0.002F) {
			fill = reserve.fill();
		}
		age++;
	}

	private static void extract(GuiGraphicsExtractor graphics, float partialTick) {
		if (!visible) {
			return;
		}
		int x = Math.max(2, graphics.guiWidth() / 2 - HOTBAR_HALF_WIDTH - OFFHAND_SPACE - WIDTH);
		int y = graphics.guiHeight() - TEXT_SPACE - HEIGHT;
		float time = age + partialTick;
		float shownFill = Mth.lerp(partialTick, previousFill, fill);

		extractLantern(graphics, x, y, shownFill, time);

		Minecraft minecraft = Minecraft.getInstance();
		String text = Integer.toString(souls);
		int color = souls == 0 ? EMPTY_COLOR : ARGB.srgbLerp((float) flash / FLASH_TICKS, TEXT_COLOR, 0xFFFFFFFF);
		graphics.text(minecraft.font, text, x + (WIDTH - minecraft.font.width(text) + 1) / 2, y + HEIGHT + 1, color, true);
	}

	/** La lanterne seule, remplie de 0 à 1. Le temps est en ticks. */
	public static void extractLantern(GuiGraphicsExtractor graphics, int x, int y, float shownFill, float time) {
		graphics.blit(RenderPipelines.GUI_TEXTURED, LANTERN, x, y, 0.0F, 0.0F, WIDTH, HEIGHT, LANTERN_SHEET, LANTERN_SHEET);
		if (shownFill > 0.0F) {
			extractSouls(graphics, x + GLASS_X, y + GLASS_Y, shownFill, time);
		}
		// Le reflet du verre passe devant les flammes.
		graphics.blit(RenderPipelines.GUI_TEXTURED, LANTERN, x + GLASS_X, y + GLASS_Y, 32.0F, 0.0F, GLASS_WIDTH, GLASS_HEIGHT,
			LANTERN_SHEET, LANTERN_SHEET);
		if (shownFill >= 1.0F) {
			extractSparks(graphics, x, y, time);
		}
	}

	/** Une petite âme seule. */
	public static void extractSoul(GuiGraphicsExtractor graphics, int x, int y) {
		graphics.blit(RenderPipelines.GUI_TEXTURED, LANTERN, x, y, 48.0F, 0.0F, SOUL_WIDTH, SOUL_HEIGHT, LANTERN_SHEET, LANTERN_SHEET);
	}

	private static void extractSouls(GuiGraphicsExtractor graphics, int x, int y, float shownFill, float time) {
		int height = Mth.clamp(Math.round(shownFill * GLASS_HEIGHT), 1, GLASS_HEIGHT);
		int frame = (int) (time / FLAME_FRAME_TICKS) % FLAME_FRAMES;
		graphics.blit(RenderPipelines.GUI_TEXTURED, FLAMES, x, y, frame * GLASS_WIDTH, (height - 1) * GLASS_HEIGHT, GLASS_WIDTH, GLASS_HEIGHT,
			FLAMES_SHEET_WIDTH, FLAMES_SHEET_HEIGHT);

		int range = Math.max(0, height - SOUL_HEIGHT);
		if (range < SOUL_HEIGHT) {
			extractSoul(graphics, x, y, 0, 0, range, time);
			if (range > 0) {
				extractSoul(graphics, x, y, 1, 0, range, time);
			}
			return;
		}
		// Assez de place pour deux âmes par colonne : une en bas, une en haut.
		int half = (range - SOUL_HEIGHT) / 2;
		for (int column = 0; column < SOUL_COLUMNS.length; column++) {
			extractSoul(graphics, x, y, column, 0, half, time);
			extractSoul(graphics, x, y, column, range - half, half, time);
		}
	}

	/** Une petite âme qui monte et descend entre base et base + range, en pixels depuis le fond de la lanterne. */
	private static void extractSoul(GuiGraphicsExtractor graphics, int x, int y, int column, int base, int range, float time) {
		float phase = column * 2.1F + base * 0.4F;
		int soulX = x + SOUL_COLUMNS[column] + Math.round(Mth.sin(time * 0.08F + phase * 1.7F));
		int soulY = y + GLASS_HEIGHT - SOUL_HEIGHT - base - Math.round(range * (0.5F + 0.5F * Mth.sin(time * 0.05F + phase)));
		extractSoul(graphics, soulX, soulY);
	}

	/** Lanterne pleine : des étincelles s'en échappent. */
	private static void extractSparks(GuiGraphicsExtractor graphics, int x, int y, float time) {
		for (int spark = 0; spark < 6; spark++) {
			float life = Mth.frac(time / 30.0F + spark / 6.0F);
			int sparkX = x + 3 + spark * 4 + Math.round(Mth.sin(time * 0.1F + spark * 2.0F));
			int sparkY = y + 7 - Math.round(life * 12.0F);
			graphics.fill(sparkX, sparkY, sparkX + 1, sparkY + 1, ARGB.color(1.0F - life, SPARK_COLOR));
		}
	}
}
