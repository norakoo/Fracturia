package com.norako.fracturia.client.dimension.sift.entity.monarch;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.norako.fracturia.dimension.sift.entity.monarch.MonarchBody;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/**
 * L'écran tremble quand le Monarch s'écrase, hurle ou frappe à proximité.
 * Suit l'option d'accessibilité « Effets de distorsion » : à 0 %, rien ne bouge.
 */
public final class MonarchQuake {
	/** Secousse entière jusqu'à NEAR blocs, nulle à partir de FAR. */
	private static final double NEAR = 10.0;
	private static final double FAR = 40.0;
	/** Inclinaison la plus forte, en degrés. */
	private static final float MAX_ANGLE = 2.0F;

	private MonarchQuake() {
	}

	public static void shake(PoseStack pose, float partialTicks) {
		Minecraft minecraft = Minecraft.getInstance();
		Entity viewer = minecraft.getCameraEntity();
		if (minecraft.level == null || viewer == null) {
			return;
		}
		float strongest = 0.0F;
		for (MonarchBody monarch : minecraft.level.getEntitiesOfClass(MonarchBody.class, viewer.getBoundingBox().inflate(FAR))) {
			float near = (float) Mth.clamp((FAR - monarch.distanceTo(viewer)) / (FAR - NEAR), 0.0, 1.0);
			strongest = Math.max(strongest, near * strength(monarch, monarch.actionTime(partialTicks)));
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
	private static float strength(MonarchBody monarch, float ticks) {
		return switch (monarch.action()) {
			case SPAWN -> Math.max(blow(ticks, 23.0F, 1.0F), blow(ticks, 44.0F, 0.4F));
			case SUMMON -> ticks >= 19.0F && ticks < 44.0F ? 0.28F : 0.0F;
			case ECHO -> blow(ticks, 20.0F, 0.4F);
			case HEEL_STOMP -> blow(ticks, 12.0F, 0.35F);
			case CALAMITY_COMBO -> Math.max(blow(ticks, 22.0F, 0.25F), blow(ticks, 57.0F, 0.5F));
			case DEATH -> blow(ticks, 67.0F, 0.8F);
			default -> 0.0F;
		};
	}

	/** Un choc net, qui retombe en 9 ticks. */
	private static float blow(float ticks, float start, float power) {
		return ticks < start ? 0.0F : power * Math.max(0.0F, 1.0F - (ticks - start) / 9.0F);
	}
}
