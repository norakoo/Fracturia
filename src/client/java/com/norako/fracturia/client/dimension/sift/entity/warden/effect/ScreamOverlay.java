package com.norako.fracturia.client.dimension.sift.entity.warden.effect;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.client.dimension.sift.entity.warden.WardenMotion;
import com.norako.fracturia.dimension.sift.entity.warden.WardenEmergence;
import com.norako.fracturia.dimension.sift.entity.warden.WardenMove;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.warden.Warden;

/** Quand un Warden proche crie, au combat ou en sortant du sol, du Sculk pulse sur les bords de l'écran. */
public final class ScreamOverlay {
	private static final Identifier TEXTURE = Fracturia.id("textures/gui/sift/warden_scream.png");
	private static final int WIDTH = 160;
	private static final int HEIGHT = 90;
	/** Portée du cri. */
	private static final double RANGE = 12.0;
	private static final float START = 14.0F;
	private static final float END = 46.0F;
	/** Le cri qu'il pousse en repérant une cible. */
	private static final float ROAR_START = 28.0F;
	private static final float ROAR_END = 66.0F;

	private ScreamOverlay() {
	}

	public static void register() {
		HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, Fracturia.id("warden_scream"),
			(graphics, deltaTracker) -> extract(graphics, deltaTracker.getGameTimeDeltaPartialTick(false)));
	}

	private static void extract(GuiGraphicsExtractor graphics, float partialTick) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.level == null || minecraft.player == null) {
			return;
		}
		float strength = 0.0F;
		for (Warden warden : minecraft.level.getEntitiesOfClass(Warden.class, minecraft.player.getBoundingBox().inflate(RANGE))) {
			if (warden.closerThan(minecraft.player, RANGE)) {
				strength = Math.max(strength, strength(warden, partialTick));
			}
		}
		if (strength <= 0.0F) {
			return;
		}
		// L'image déborde un peu et se resserre à chaque pulsation.
		int margin = Math.round((1.0F - strength) * 0.12F * graphics.guiWidth());
		graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, -margin, -margin, 0.0F, 0.0F, graphics.guiWidth() + 2 * margin, graphics.guiHeight() + 2 * margin,
			WIDTH, HEIGHT, WIDTH, HEIGHT, ARGB.white(strength));
	}

	private static float strength(Warden warden, float partialTick) {
		WardenMotion motion = WardenMotion.of(warden, partialTick);
		if (motion.move() == WardenMove.SCREAM) {
			return pulse(motion.seconds() * 20.0F, START, END);
		}
		if (motion == WardenMotion.NONE && warden.hasPose(Pose.ROARING)) {
			return pulse(warden.roarAnimationState.getTimeInMillis(warden.tickCount + partialTick) / 50.0F, ROAR_START, ROAR_END);
		}
		if (motion == WardenMotion.NONE && warden.emergeAnimationState.isStarted()) {
			return pulse(warden.emergeAnimationState.getTimeInMillis(warden.tickCount + partialTick) / 50.0F, WardenEmergence.ROAR_START, WardenEmergence.ROAR_END);
		}
		return 0.0F;
	}

	private static float pulse(float ticks, float start, float end) {
		float envelope = Mth.clamp((ticks - start) / 3.0F, 0.0F, 1.0F) * Mth.clamp((end - ticks) / 12.0F, 0.0F, 1.0F);
		return envelope * (0.72F + 0.28F * Mth.sin(ticks * Mth.TWO_PI / 5.0F));
	}
}
