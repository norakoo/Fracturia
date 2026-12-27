package com.norako.fracturia.client.entity.player;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

/**
 * Le trident part de la main qui le lance, et y revient. Le jeu, lui, le fait partir d'entre les yeux : on ne change que ce qu'on
 * voit, pas sa vraie trajectoire, donc il touche toujours ce que vise le joueur.
 */
public final class TridentFlight {
	/** Sa main au moment du lancer, vue par ses yeux, en blocs : x à droite, y en haut, z vers lui. */
	private static final Vector3d THROWING = new Vector3d(0.36, -0.16, -1);
	/** La même, sur un joueur vu de l'extérieur : à droite, en haut, puis devant, depuis ses yeux. */
	private static final double ASIDE = 0.4;
	private static final double ABOVE = 0.1;
	private static final double AHEAD = 0.5;
	/** Il rejoint sa vraie trajectoire en ce nombre de ticks. */
	private static final double JOINS = 5;
	/** Apparu depuis plus longtemps, on ne l'a pas vu partir. */
	private static final double FRESH = 3;
	private static final double NEAR = 6;
	/** Au retour, il se tourne vers sa main à partir de cette distance, en blocs. */
	private static final double RETURNS = 7;
	private static final Vector3d CATCHING = new Vector3d(0.4, -0.4, -0.9);

	private static final Map<ThrownTrident, Vec3> THROWN = new WeakHashMap<>();

	private TridentFlight() {
	}

	/** De combien le dessiner à côté de sa vraie place, en blocs. */
	public static Vec3 offset(ThrownTrident trident, float partialTicks) {
		if (!(trident.getOwner() instanceof Player owner)) {
			return Vec3.ZERO;
		}
		Vec3 eyes = owner.getEyePosition(partialTicks);
		if (trident.isNoPhysics()) {
			double far = trident.getPosition(partialTicks).distanceTo(eyes);
			return from(owner, CATCHING, eyes, partialTicks).scale(1 - Curve.smooth(far, 1, RETURNS));
		}
		double age = trident.tickCount + partialTicks;
		Vec3 start = THROWN.computeIfAbsent(trident, key -> age > FRESH || trident.getPosition(partialTicks).distanceTo(eyes) > NEAR ? Vec3.ZERO
			: from(owner, THROWING, eyes, partialTicks));
		return start.scale(1 - Curve.smooth(age, 0, JOINS));
	}

	/** De ses yeux à sa main. */
	private static Vec3 from(Player owner, Vector3d hand, Vec3 eyes, float partialTicks) {
		double side = PlayerAnimator.throwingArm(owner) == HumanoidArm.LEFT ? -1 : 1;
		Minecraft minecraft = Minecraft.getInstance();
		if (owner == minecraft.player && minecraft.options.getCameraType().isFirstPerson()) {
			return RodTip.world(new Vector3d(side * hand.x, hand.y, hand.z)).subtract(eyes);
		}
		Vec3 ahead = owner.getViewVector(partialTicks);
		double yaw = Math.toRadians(owner.getViewYRot(partialTicks));
		return new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw)).scale(side * ASIDE).add(0, ABOVE, 0).add(ahead.scale(AHEAD));
	}
}
