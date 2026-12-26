package com.norako.fracturia.client.dimension.sift.entity.humbler_burrower;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.norako.fracturia.dimension.sift.entity.humbler_burrower.HumblerBurrower;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/**
 * L'écran tremble quand un Humbler Burrower jaillit, retombe ou plonge à proximité.
 * Suit l'option d'accessibilité « Effets de distorsion » : à 0 %, rien ne bouge.
 */
public final class BurrowerQuake {
	/** Secousse entière jusqu'à NEAR blocs, nulle à partir de FAR. */
	private static final double NEAR = 5.0;
	private static final double FAR = 20.0;
	/** Inclinaison la plus forte, en degrés. */
	private static final float MAX_ANGLE = 1.6F;

	private BurrowerQuake() {
	}

	public static void shake(PoseStack pose, float partialTicks) {
		Minecraft minecraft = Minecraft.getInstance();
		Entity viewer = minecraft.getCameraEntity();
		if (minecraft.level == null || viewer == null) {
			return;
		}
		float strongest = 0.0F;
		for (HumblerBurrower burrower : minecraft.level.getEntitiesOfClass(HumblerBurrower.class, viewer.getBoundingBox().inflate(FAR))) {
			float near = (float) Mth.clamp((FAR - burrower.distanceTo(viewer)) / (FAR - NEAR), 0.0, 1.0);
			strongest = Math.max(strongest, near * strength(burrower, burrower.actionTicks() + partialTicks));
		}
		float angle = strongest * MAX_ANGLE * minecraft.options.screenEffectScale().get().floatValue();
		if (angle > 0.0F) {
			float time = viewer.tickCount + partialTicks;
			pose.rotateDegrees(Axis.XP, angle * 0.8F * Mth.sin(time * 3.3F));
			pose.rotateDegrees(Axis.YP, angle * 0.6F * Mth.sin(time * 2.7F + 1.0F));
			pose.rotateDegrees(Axis.ZP, angle * Mth.sin(time * 2.2F + 2.0F));
		}
	}

	/** De 0 à 1. */
	private static float strength(HumblerBurrower burrower, float ticks) {
		return switch (burrower.action()) {
			case SPAWN -> Math.max(rumble(ticks, 38.0F, 0.2F), Math.max(blow(ticks, 38.0F, 0.8F), blow(ticks, 52.0F, 0.9F)));
			case EMERGE -> Math.max(rumble(ticks, 15.0F, 0.45F), Math.max(blow(ticks, 15.0F, 1.0F), blow(ticks, 29.0F, 0.9F)));
			case DIG -> Math.max(blow(ticks, 10.0F, 0.6F), ticks < 28.0F ? 0.15F : 0.0F);
			case DUG_UP -> Math.max(blow(ticks, 0.0F, 0.7F), blow(ticks, 15.0F, 0.8F));
			case POISON -> Math.max(blow(ticks, 9.0F, 0.5F), blow(ticks, 17.0F, 0.4F));
			case DEATH -> blow(ticks, 27.0F, 0.8F);
			default -> 0.0F;
		};
	}

	/** Un grondement qui monte jusqu'à cet instant. */
	private static float rumble(float ticks, float end, float power) {
		return ticks < end ? power * ticks / end : 0.0F;
	}

	/** Un choc net, qui retombe en 8 ticks. */
	private static float blow(float ticks, float start, float power) {
		return ticks < start ? 0.0F : power * Math.max(0.0F, 1.0F - (ticks - start) / 8.0F);
	}
}
