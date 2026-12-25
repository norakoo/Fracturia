package com.norako.fracturia.dimension.sift.entity.sprout;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Un faisceau de vie, du Sprout ou de l'Harmonizer, tel que le joueur le voit : il jaillit vers le Sifter, puis se retire vers lui quand il casse. */
public final class LifeBeam {
	private static final float GROW_TICKS = 4.0F;
	private static final float SNAP_TICKS = 5.0F;
	/** Hauteur d'où part celui du Sprout, au milieu de ses tentacules. */
	private static final double SPROUT_ORIGIN = 2.64;

	private final float width;
	private Entity target;
	private int age;
	private int snapped;

	/** Celui du Sprout. */
	public LifeBeam() {
		this(1.0F);
	}

	/** @param width épaisseur, par rapport à celle du Sprout */
	public LifeBeam(float width) {
		this.width = width;
	}

	/** Appelé à chaque tick chez le joueur, avec le Sifter visé, ou rien quand le lien est rompu. */
	public void tick(Entity aimed) {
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
		return shape(sprout, SPROUT_ORIGIN, partialTick);
	}

	/** Où en est le faisceau, dans le repère de celui qui le lance, à cette hauteur. */
	public Shape shape(Entity source, double origin, float partialTick) {
		Vec3 end = target.getPosition(partialTick).add(0.0, target.getBbHeight() * 0.6, 0.0).subtract(source.getPosition(partialTick));
		float tail = snapped == 0 ? 0.0F : Mth.clamp((snapped + partialTick) / SNAP_TICKS, 0.0F, 1.0F);
		float head = Mth.clamp((age + partialTick) / GROW_TICKS, 0.0F, 1.0F);
		return new Shape(new Vec3(0.0, origin, 0.0), end, tail, head, width, source.tickCount + partialTick);
	}

	/**
	 * @param tail, head partie visible du trajet, de 0 (celui qui le lance) à 1 (le Sifter)
	 * @param width      épaisseur, par rapport à celle du Sprout
	 * @param time       temps écoulé, en ticks, pour faire tourner les brins
	 */
	public record Shape(Vec3 start, Vec3 end, float tail, float head, float width, float time) {
	}
}
