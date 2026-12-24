package com.norako.fracturia.client.dimension.sift.entity.warden;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.norako.fracturia.dimension.sift.entity.warden.WardenDeath;
import com.norako.fracturia.dimension.sift.entity.warden.WardenEmergence;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.warden.Warden;

/**
 * L'écran tremble quand un Warden sort du sol, crie, frappe le sol ou s'effondre à proximité.
 * Suit l'option d'accessibilité « Effets de distorsion » : à 0 %, rien ne bouge.
 */
public final class WardenQuake {
	/** Secousse entière jusqu'à NEAR blocs, nulle à partir de FAR. */
	private static final double NEAR = 8.0;
	private static final double FAR = 32.0;
	/** Inclinaison la plus forte, en degrés, au moment du cri. */
	private static final float MAX_ANGLE = 1.8F;

	private WardenQuake() {
	}

	public static void shake(PoseStack pose, float partialTicks) {
		Minecraft minecraft = Minecraft.getInstance();
		Entity viewer = minecraft.getCameraEntity();
		if (minecraft.level == null || viewer == null) {
			return;
		}
		float strongest = 0.0F;
		float time = 0.0F;
		for (Warden warden : minecraft.level.getEntitiesOfClass(Warden.class, viewer.getBoundingBox().inflate(FAR))) {
			float ticks = warden.tickCount + partialTicks;
			float distance = (float) Mth.clamp((FAR - warden.distanceTo(viewer)) / (FAR - NEAR), 0.0, 1.0);
			float strength = strength(warden, partialTicks) * distance;
			if (strength > strongest) {
				strongest = strength;
				time = ticks;
			}
		}
		float angle = strongest * MAX_ANGLE * minecraft.options.screenEffectScale().get().floatValue();
		if (angle > 0.0F) {
			pose.rotateDegrees(Axis.XP, angle * 0.7F * Mth.sin(time * 3.1F));
			pose.rotateDegrees(Axis.YP, angle * 0.7F * Mth.sin(time * 2.6F + 1.0F));
			pose.rotateDegrees(Axis.ZP, angle * Mth.sin(time * 2.1F + 2.0F));
		}
	}

	/** De 0 à 1. */
	private static float strength(Warden warden, float partialTicks) {
		WardenMotion motion = WardenMotion.of(warden, partialTicks);
		float ticks = motion.seconds() * 20.0F;
		if (motion.dead()) {
			return blow(ticks, WardenDeath.FALL, 0.45F);
		}
		if (motion.move() != null) {
			return switch (motion.move()) {
				case SLAM -> blow(ticks, 19.0F, 0.9F);
				case SCREAM -> 0.7F * Mth.clamp((ticks - 16.0F) / 3.0F, 0.0F, 1.0F) * Mth.clamp((42.0F - ticks) / 12.0F, 0.0F, 1.0F);
				case STUN -> blow(ticks, 18.0F, 0.4F);
				case SURFACE -> Math.max(ticks < 12.0F ? 0.15F : 0.0F, Math.max(blow(ticks, 12.0F, 0.5F), blow(ticks, 23.0F, 0.6F)));
				default -> 0.0F;
			};
		}
		return warden.emergeAnimationState.isStarted()
			? emergence(warden.emergeAnimationState.getTimeInMillis(warden.tickCount + partialTicks) / 50.0F)
			: 0.0F;
	}

	/** L'apparition : grondement sous terre, coup de chaque main sur le sol, corps qui s'arrache, puis le cri. */
	private static float emergence(float ticks) {
		if (ticks < 0.0F || ticks > WardenEmergence.DURATION) {
			return 0.0F;
		}
		float rumble = ticks < 84.0F ? 0.12F * Math.min(1.0F, Math.min(ticks, 84.0F - ticks) / 8.0F) : 0.0F;
		float blows = Math.max(blow(ticks, 26.0F, 0.35F), Math.max(blow(ticks, 38.0F, 0.35F), blow(ticks, 64.0F, 0.3F)));
		float roar = Mth.clamp((ticks - WardenEmergence.ROAR_START) / 3.0F, 0.0F, 1.0F)
			* Mth.clamp((WardenEmergence.ROAR_END - ticks) / 16.0F, 0.0F, 1.0F);
		return Math.max(roar, Math.max(rumble, blows));
	}

	/** Un choc net, qui retombe en 8 ticks. */
	private static float blow(float ticks, float start, float power) {
		return ticks < start ? 0.0F : power * Math.max(0.0F, 1.0F - (ticks - start) / 8.0F);
	}
}
