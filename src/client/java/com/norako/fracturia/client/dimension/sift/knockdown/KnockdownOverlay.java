package com.norako.fracturia.client.dimension.sift.knockdown;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.dimension.sift.knockdown.Knockdown;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

/** Quand la tête du joueur cogne le sol, ses yeux se ferment, papillonnent, puis se rouvrent. */
public final class KnockdownOverlay {
	/** Paupières fermées de 0 à 1, à chaque instant depuis que la tête a touché le sol. Entre deux, on glisse de l'un à l'autre. */
	private static final float[][] EYELIDS = {{-1.0F, 0.0F}, {1.0F, 1.0F}, {3.0F, 1.0F}, {9.0F, 0.25F}, {14.0F, 0.62F}, {21.0F, 0.08F}, {26.0F, 0.32F}, {33.0F, 0.0F}};
	/** Bord flou des paupières, en part de la hauteur de l'écran. */
	private static final float SOFT = 0.22F;
	private static final int BLACK = 0xFF000000;

	private KnockdownOverlay() {
	}

	public static void register() {
		KnockdownHud.register();
		HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, Fracturia.id("knockdown"),
			(graphics, deltaTracker) -> extract(graphics, deltaTracker.getGameTimeDeltaPartialTick(false)));
	}

	private static void extract(GuiGraphicsExtractor graphics, float partialTick) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player == null || !minecraft.options.getCameraType().isFirstPerson()) {
			return;
		}
		float ticks = Knockdown.ticks(minecraft.player, partialTick);
		float closed = ticks == Knockdown.STANDING ? 0.0F : eyelids(ticks - Knockdown.LANDING);
		if (closed <= 0.0F) {
			return;
		}
		int width = graphics.guiWidth();
		int height = graphics.guiHeight();
		int soft = Math.round(SOFT * height);
		int edge = Math.round(closed * (height / 2.0F + soft)) - soft;
		int clear = ARGB.color(0, BLACK);
		graphics.fill(0, 0, width, Math.max(0, edge), BLACK);
		graphics.fillGradient(0, edge, width, edge + soft, BLACK, clear);
		graphics.fillGradient(0, height - edge - soft, width, height - edge, clear, BLACK);
		graphics.fill(0, height - Math.max(0, edge), width, height, BLACK);
	}

	private static float eyelids(float ticks) {
		for (int i = 1; i < EYELIDS.length; i++) {
			if (ticks < EYELIDS[i][0]) {
				float progress = (ticks - EYELIDS[i - 1][0]) / (EYELIDS[i][0] - EYELIDS[i - 1][0]);
				return Mth.lerp(KnockdownView.ease(progress), EYELIDS[i - 1][1], EYELIDS[i][1]);
			}
		}
		return 0.0F;
	}
}
