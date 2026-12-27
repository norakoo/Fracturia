package com.norako.fracturia.client.entity.player;

import static com.norako.fracturia.client.entity.player.Curve.key;
import static com.norako.fracturia.client.entity.player.Curve.smooth;
import static com.norako.fracturia.client.entity.player.Curve.wave;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.TridentItem;
import org.joml.Matrix4d;
import org.joml.Vector3d;
import org.jspecify.annotations.Nullable;

/**
 * Quand il sort son trident, il donne un coup de pied dans le bas du manche et le fait tourner dans sa main. Puis, immobile, il
 * le plante à côté de lui comme un dieu des mers : le corps tourné vers le manche, le regard droit devant.
 */
final class TridentStance {
	/** Instants de la sortie, en secondes : le pied touche le manche, le dernier tour finit, le trident frappe le sol, il tient sa pose. */
	private static final double KICK = 0.26;
	private static final double SPUN = 1.1;
	static final double SLAM = 1.24;
	static final double DRAWN = 1.6;
	private static final double TURNS = 3;

	/** Du bout du manche à l'endroit que le jeu met dans sa main, en pixels. */
	private static final double SHAFT = 14;
	/** Où sa main serre le manche, depuis le bout : planté, puis pendant qu'il tourne. */
	private static final double HIGH_GRIP = 20.5;
	private static final double MIDDLE_GRIP = 15.5;

	/** Sa main, planté puis pendant les tours : le bras assez écarté pour que le trident passe à côté de lui. */
	private static final Vector3d RESTING = new Vector3d(-9.4, -HIGH_GRIP, -4.6);
	private static final Vector3d SPINNING = new Vector3d(-10.2, -20.6, -4.4);
	/** De combien le manche penche vers l'extérieur et vers l'avant. */
	private static final double LEANS_OUT = 0.05;
	private static final double LEANS_AHEAD = 0.04;

	/** Le creux de sa main, vu du coude. */
	private static final Vector3d PALM = new Vector3d(-0.6, 5.3, 0);
	private static final Vector3d ELBOW = new Vector3d(0.75, 0.9, 0.15);
	/** Ses trois pointes s'ouvrent face à celui qui le regarde. */
	private static final Vector3d PRONGS = new Vector3d(-1, 0, -0.3);

	/** Le pied droit : écart, avant, hauteur, pointe. Il s'arme derrière, balaie le bas du manche et revient se poser. */
	private static final Curve FOOT = Curve.of(key(0, 3.9, 3.2, 0, 50), key(0.13, 4.2, 6.2, 2.6, 30), key(KICK, 7, -4, 2.8, 8), key(0.36, 7.2, -8, 5.6, 4), key(0.52, 5.6, -3, 3.4, 20),
		key(0.72, 3.9, 3.2, 0, 50), key(1, 3.9, 3.2, 0, 50));

	private TridentStance() {
	}

	/** La main qui tient un trident, d'abord la principale ; null s'il n'en a pas. */
	static @Nullable HumanoidArm holding(Player player) {
		if (player.getMainHandItem().getItem() instanceof TridentItem) {
			return player.getMainArm();
		}
		return player.getOffhandItem().getItem() instanceof TridentItem ? player.getMainArm().getOpposite() : null;
	}

	/**
	 * Pour un droitier.
	 *
	 * @param time pour sa respiration
	 * @param draw depuis quand il a sorti son trident
	 */
	private static GesturePose stand(double time, double draw) {
		double breath = wave(time, 3.6);
		double drift = wave(time - 0.3, 3.6);
		double slow = wave(time, 7.2);
		double kick = smooth(draw, 0.08, KICK) * (1 - smooth(draw, 0.36, 0.72));
		double windup = smooth(draw, 0, 0.13) * (1 - smooth(draw, 0.13, KICK));
		double spin = smooth(draw, 0.2, 0.4) * (1 - smooth(draw, 0.95, SLAM));
		double slam = smooth(draw, SPUN, SLAM) * (1 - smooth(draw, SLAM, DRAWN));
		// Il accompagne chaque tour de tout son corps, de moins en moins.
		double sway = spin * Math.sin(2 * Math.PI * TURNS * turned(draw));
		double bounce = spin * Math.cos(2 * Math.PI * TURNS * turned(draw));
		PlayerPose pose = new PlayerPose().moveHips(0.3 + 0.45 * slow + 1.5 * (kick + windup) + 0.5 * sway, 0.4 - 0.12 * breath + 0.35 * kick + 0.5 * windup + 0.3 * bounce + 1.7 * slam, 0.3 + 0.9 * kick - 0.9 * windup - 0.3 * bounce)
			.turn(PlayerJoint.HIPS, -2 - 11 * kick + 8 * windup + 2 * bounce + 5 * slam, 30 - 26 * kick + 10 * windup - 9 * spin + 4 * sway, slow + 1.5 * sway)
			.turn(PlayerJoint.CHEST, -4 - 2.8 * breath + 6 * kick + 3 * bounce + 13 * slam, 16 + 1.6 * slow - 4 * spin + 7 * sway - 6 * slam, -1.4 * slow - 4 * spin - 2.5 * sway)
			.aimHead(-3 - 1.3 * drift + 15 * windup + 11 * kick + 2.5 * bounce + 11 * slam, 1.5 * slow + 18 * Math.max(kick, windup) + 5 * spin, 2.5 * sway)
			.foot(true, 2.8, -3.8, 0, -6, 0);
		double[] foot = FOOT.at(draw);
		pose.foot(false, foot[0], foot[1], foot[2], foot[3], 0);
		pose.arm(true, -13 + 2.5 * drift - 24 * kick + 14 * windup - 7 * bounce + 8 * slam, 15 + 2.5 * breath + 30 * spin + 5 * sway + 8 * slam, 26 + 3.5 * drift + 18 * spin + 6 * bounce, 0);

		pose.reach(false, new Vector3d(RESTING).lerp(SPINNING, spin), ELBOW);
		Vector3d hand = pose.place()[PlayerJoint.RIGHT_FOREARM.ordinal()].transformPosition(new Vector3d(PALM));
		// Le bas part vers l'avant, les pointes vers l'arrière.
		double angle = 2 * Math.PI * TURNS * turned(draw);
		Vector3d up = new Vector3d(-LEANS_OUT * (1 - spin), -1, -LEANS_AHEAD * (1 - spin)).normalize().rotateX(angle);
		Vector3d prongs = new Vector3d(PRONGS).rotateX(angle);
		// Il glisse dans sa main : par le milieu pour tourner, puis jusqu'au sol.
		double falls = Math.clamp((draw - SPUN) / (SLAM - SPUN), 0, 1);
		double middle = smooth(draw, 0.2, 0.34) * (1 - falls * falls);
		double planted = draw < KICK || draw >= SPUN ? hand.y / up.y : HIGH_GRIP;
		double grip = planted + (MIDDLE_GRIP - planted) * middle;
		return new GesturePose(pose, new GesturePose.Hold(hand.fma(SHAFT - grip, up), up, prongs), null);
	}

	/** Où en sont les tours, de 0 à 1 : lancé d'un coup par le pied, le trident ralentit peu à peu. */
	private static double turned(double draw) {
		return 1 - Math.pow(1 - Math.clamp((draw - KICK) / (SPUN - KICK), 0, 1), 1.5);
	}

	/** Le corps, et de combien le trident s'écarte de sa place habituelle, vu du coude. */
	record Shown(PlayerPose body, Matrix4d held) {
	}

	static Shown at(double time, double draw, HumanoidArm arm, HeldShape shape) {
		boolean left = arm == HumanoidArm.LEFT;
		GesturePose stand = stand(time, draw);
		return new Shown(left ? stand.body().mirror() : stand.body(), stand.shift(false, left, shape));
	}

	/** La traînée des pointes pendant les tours, ou null. @param ground où est le sol dans le modèle */
	static @Nullable SwingTrail trail(double time, double draw, HumanoidArm arm, double ground) {
		if (draw <= KICK || draw >= SLAM) {
			return null;
		}
		List<GesturePose.Hold> holds = new ArrayList<>();
		for (int i = 0; i <= SwingTrail.LOOKS; i++) {
			GesturePose.Hold hold = stand(time, Math.max(KICK, draw - i * SwingTrail.LOOK_BACK)).right();
			hold.point().y += ground;
			if (arm == HumanoidArm.LEFT) {
				hold.point().x *= -1;
				hold.direction().x *= -1;
			}
			holds.add(hold);
		}
		return SwingTrail.Edge.TRIDENT.trail(holds, 1, 1.0 / 16);
	}
}
