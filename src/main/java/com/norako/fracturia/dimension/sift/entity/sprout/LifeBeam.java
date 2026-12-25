package com.norako.fracturia.dimension.sift.entity.sprout;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Le faisceau d'un Sprout tel que le joueur le voit : il jaillit vers le Sifter, puis se retire vers lui quand il casse. */
public final class LifeBeam {
	private static final float GROW_TICKS = 4.0F;
	private static final float SNAP_TICKS = 5.0F;
	/** Hauteur d'où il part, au milieu des tentacules. */
	private static final double ORIGIN = 2.64;

	private Entity target;
	private int age;
	private int snapped;

	/** Appelé à chaque tick chez le joueur, avec le Sifter visé, ou rien quand le lien est rompu. */
	void tick(Entity aimed) {
		if (aimed != null) {
			age = aimed == target ? age + 1 : 0;
			target = aimed;
			snapped = 0;
		} else if (target != null && ++snapped > SNAP_TICKS) {
			target = null;
		}
	}

	public boolean isVisible() {
		return target != null;
	}

	/** Où en est le faisceau, dans le repère du Sprout. */
	public Shape shape(Sprout sprout, float partialTick) {
		Vec3 end = target.getPosition(partialTick).add(0.0, target.getBbHeight() * 0.6, 0.0).subtract(sprout.getPosition(partialTick));
		float tail = snapped == 0 ? 0.0F : Mth.clamp((snapped + partialTick) / SNAP_TICKS, 0.0F, 1.0F);
		float head = Mth.clamp((age + partialTick) / GROW_TICKS, 0.0F, 1.0F);
		return new Shape(new Vec3(0.0, ORIGIN, 0.0), end, tail, head, sprout.tickCount + partialTick);
	}

	/**
	 * @param tail, head partie visible du trajet, de 0 (le Sprout) à 1 (le Sifter)
	 * @param time       temps écoulé, en ticks, pour faire tourner les brins
	 */
	public record Shape(Vec3 start, Vec3 end, float tail, float head, float time) {
	}
}
