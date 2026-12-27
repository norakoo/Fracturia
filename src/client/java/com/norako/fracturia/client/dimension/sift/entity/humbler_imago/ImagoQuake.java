package com.norako.fracturia.client.dimension.sift.entity.humbler_imago;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.norako.fracturia.dimension.sift.entity.humbler_imago.HumblerImago;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/**
 * L'écran tremble quand un Humbler Imago frappe le sol, rugit ou s'effondre à proximité.
 * Suit l'option d'accessibilité « Effets de distorsion » : à 0 %, rien ne bouge.
 */
public final class ImagoQuake {
	/** Secousse entière jusqu'à NEAR blocs, nulle à partir de FAR. */
	private static final double NEAR = 14.0;
	private static final double FAR = 48.0;
	/** Inclinaison la plus forte, en degrés. */
	private static final float MAX_ANGLE = 2.0F;

	private ImagoQuake() {
	}

	public static void shake(PoseStack pose, float partialTicks) {
		Minecraft minecraft = Minecraft.getInstance();
		Entity viewer = minecraft.getCameraEntity();
		if (minecraft.level == null || viewer == null) {
			return;
		}
		float strongest = 0.0F;
		for (HumblerImago imago : minecraft.level.getEntitiesOfClass(HumblerImago.class, viewer.getBoundingBox().inflate(FAR))) {
			float near = (float) Mth.clamp((FAR - imago.distanceTo(viewer)) / (FAR - NEAR), 0.0, 1.0);
			strongest = Math.max(strongest, near * strength(imago, imago.actionTicks() + partialTicks));
		}
		float angle = strongest * MAX_ANGLE * minecraft.options.screenEffectScale().get().floatValue();
		if (angle > 0.0F) {
			float time = viewer.tickCount + partialTicks;
			pose.rotateDegrees(Axis.XP, angle * 0.8F * Mth.sin(time * 3.1F));
			pose.rotateDegrees(Axis.YP, angle * 0.6F * Mth.sin(time * 2.5F + 1.0F));
			pose.rotateDegrees(Axis.ZP, angle * Mth.sin(time * 2.1F + 2.0F));
		}
	}

	/** De 0 à 1. */
	private static float strength(HumblerImago imago, float ticks) {
		return switch (imago.action()) {
			case SPAWN -> max(between(ticks, 2.0F, 59.0F, 0.2F), blow(ticks, 23.0F, 0.4F), blow(ticks, 31.0F, 0.4F), blow(ticks, 59.0F, 0.6F), blow(ticks, 69.0F, 1.0F), between(ticks, 82.0F, 110.0F, 0.45F));
			case LIMB_IMPACT -> blow(ticks, 28.0F, 0.9F);
			case FLICK -> blow(ticks, 24.0F, 0.45F);
			case TOXIC_SPRAY -> blow(ticks, 29.0F, 0.3F);
			case MYRIAD_STOMPS -> max(between(ticks, 4.0F, 14.0F, 0.3F), between(ticks, 23.0F, 71.0F, 0.42F), between(ticks, 80.0F, 104.0F, 0.2F));
			case STUN_FALL -> blow(ticks, 11.0F, 0.8F);
			case DEATH -> max(between(ticks, 2.0F, 40.0F, 0.2F), blow(ticks, 89.0F, 1.0F), between(ticks, 89.0F, 115.0F, 0.4F), blow(ticks, 115.0F, 0.8F));
			default -> 0.0F;
		};
	}

	private static float max(float... values) {
		float strongest = 0.0F;
		for (float value : values) {
			strongest = Math.max(strongest, value);
		}
		return strongest;
	}

	/** Un tremblement constant entre ces deux instants. */
	private static float between(float ticks, float start, float end, float power) {
		return ticks >= start && ticks < end ? power : 0.0F;
	}

	/** Un choc net, qui retombe en 9 ticks. */
	private static float blow(float ticks, float start, float power) {
		return ticks < start ? 0.0F : power * Math.max(0.0F, 1.0F - (ticks - start) / 9.0F);
	}
}
