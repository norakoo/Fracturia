package com.norako.fracturia.client.entity.player;

import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TridentItem;
import org.joml.Matrix4f;

/** Ce qui fait vivre ses mains à la première personne : la marche, les sauts, la caméra, et l'objet qu'il sort. */
final class HandMotion {
	/** Autour de quoi l'objet tourne, à droite de l'écran, en blocs. */
	private static final float PIVOT_X = 0.6F;
	private static final float PIVOT_Y = -0.62F;
	private static final float PIVOT_Z = -0.75F;

	/** Raideur et frottement des ressorts, par tick. */
	private static final double STIFFNESS = 0.3;
	private static final double FRICTION = 0.42;

	/** Le jeu range un objet en trois ticks avant de montrer le suivant. */
	private static final double LOWERING = 0.36;
	private static final double HIDDEN = 0.75;

	/** Une valeur qui rattrape sa cible en la dépassant un peu. */
	private static final class Spring {
		private final Smooth value = new Smooth();
		private double speed;

		void pull(double target) {
			speed = (speed + (target - value.now) * STIFFNESS) * (1 - FRICTION);
			value.next(value.now + speed);
		}

		void push(double amount) {
			speed += amount;
		}

		float at(double partial) {
			return (float) value.at(partial);
		}
	}

	/** Plus un objet est lourd, plus il met de temps à arriver, et plus il retombe. */
	private enum Heft {
		LIGHT(0.26, 25, 0, 1.2), BLADE(0.42, 55, 38, 1.5), HEAVY(0.6, 68, 12, 2.1),
		/** L'arbalète monte bien droite. */
		STEADY(0.5, 14, 0, 1.2);

		private final double time;
		private final double tilt;
		private final double roll;
		private final double overshoot;

		Heft(double time, double tilt, double roll, double overshoot) {
			this.time = time;
			this.tilt = tilt;
			this.roll = roll;
			this.overshoot = overshoot;
		}

		static Heft of(ItemStack item) {
			if (item.getItem() instanceof CrossbowItem) {
				return STEADY;
			}
			if (item.getItem() instanceof MaceItem || item.is(ItemTags.AXES) || item.getItem() instanceof TridentItem || item.getItem() instanceof ShieldItem
				|| item.is(ItemTags.SPEARS)) {
				return HEAVY;
			}
			return item.isDamageableItem() ? BLADE : LIGHT;
		}
	}

	/** L'objet montré dans une main. */
	private static final class Shown {
		private ItemStack item = ItemStack.EMPTY;
		private double since = -100;
		private double hiding = -1;
	}

	private final Spring turnX = new Spring();
	private final Spring turnY = new Spring();
	private final Spring height = new Spring();
	private final Shown main = new Shown();
	private final Shown off = new Shown();
	private float lastX;
	private float lastY;
	private boolean started;

	/** @param landed hauteur dont il vient de tomber, ou 0 s'il n'est pas en train d'atterrir */
	void tick(Player player, double dy, boolean grounded, double landed) {
		float x = player.getXRot();
		float y = player.getYRot();
		double byX = started ? Math.clamp(x - lastX, -30, 30) : 0;
		double byY = started ? Math.clamp(Mth.wrapDegrees(y - lastY), -30, 30) : 0;
		lastX = x;
		lastY = y;
		started = true;
		turnX.pull(byX);
		turnY.pull(byY);
		height.pull(grounded ? 0 : Math.clamp(-dy * 0.16, -0.07, 0.11));
		if (landed > 0) {
			height.push(-Math.min(0.12, 0.035 + 0.03 * landed));
		}
	}

	/**
	 * @param step    où il en est de ses pas, comme le balancement de la caméra du jeu
	 * @param stride  l'ampleur de ses pas, de 0 à 0,1
	 * @param running de 0 à 1
	 * @param time    en secondes
	 */
	Matrix4f sway(boolean left, double partial, double step, double stride, double running, double time) {
		float side = left ? -1 : 1;
		double pace = Math.min(1, stride * 10);
		double phase = step * Math.PI - 0.35;
		double strength = pace * (1 + 0.9 * running);
		double breath = (1 - pace) * Math.sin(time * 1.6 + (left ? 0.8 : 0));
		float moveX = (float) (0.016 * strength * Math.sin(phase) - side * 0.05 * running * pace);
		float moveY = (float) (-0.014 * strength * Math.abs(Math.cos(phase + side * 0.25)) + 0.005 * breath - 0.03 * running * pace);
		float moveZ = (float) (0.012 * strength * Math.sin(phase * 2) * side);
		moveX += -0.0024F * turnY.at(partial);
		moveY += 0.0022F * turnX.at(partial) + height.at(partial);
		float pitch = (float) (-0.35 * turnX.at(partial) + 60 * height.at(partial) + 0.5 * breath - 7 * running * pace + 1.4 * strength * Math.cos(phase * 2));
		float yaw = (float) (-0.3 * turnY.at(partial) + side * 9 * running * pace);
		float roll = (float) (-0.22 * turnY.at(partial) + 1.8 * strength * Math.sin(phase) + side * 5 * running * pace);
		return around(side, moveX, moveY, moveZ, pitch, yaw, roll);
	}

	/**
	 * L'objet qui sort ou qui est rangé, selon son poids.
	 *
	 * @param shown  l'objet que le jeu montre
	 * @param wanted celui qu'il a vraiment en main
	 * @param ticks  l'heure, en ticks
	 */
	Matrix4f draw(InteractionHand hand, boolean left, ItemStack shown, ItemStack wanted, double ticks) {
		float side = left ? -1 : 1;
		Shown state = hand == InteractionHand.MAIN_HAND ? main : off;
		if (!ItemStack.isSameItem(shown, state.item)) {
			state.since = ticks;
			state.hiding = -1;
		}
		state.item = shown;
		if (!ItemStack.isSameItem(shown, wanted)) {
			if (state.hiding < 0) {
				state.hiding = ticks;
			}
			double down = Math.min(1, (ticks - state.hiding) * LOWERING);
			return around(side, 0, (float) (-HIDDEN * down * down), 0, (float) (-20 * down), 0, 0);
		}
		if (state.hiding >= 0) {
			// Le même objet revient : il remonte simplement.
			state.hiding = -1;
			state.since = ticks;
		}
		Heft heft = Heft.of(shown);
		double t = (ticks - state.since) / 20 / heft.time;
		if (t >= 1) {
			return new Matrix4f();
		}
		double late = Math.clamp(1.25 * t - 0.25, 0, 1);
		double up = 1 - back(t, heft.overshoot);
		double turn = 1 - back(late, heft.overshoot);
		return around(side, 0, (float) (-HIDDEN * up), (float) (0.1 * up), (float) (-heft.tilt * turn), 0, (float) (side * heft.roll * turn));
	}

	/** Sa main est vide tout de suite : rien à ranger. */
	void emptied(InteractionHand hand) {
		Shown state = hand == InteractionHand.MAIN_HAND ? main : off;
		state.item = ItemStack.EMPTY;
		state.since = -100;
		state.hiding = -1;
	}

	/** De 0 à 1, en dépassant 1 un instant. */
	private static double back(double t, double overshoot) {
		double u = Math.clamp(t, 0, 1) - 1;
		return 1 + (overshoot + 1) * u * u * u + overshoot * u * u;
	}

	static Matrix4f around(float side, float x, float y, float z, float pitch, float yaw, float roll) {
		return new Matrix4f().translate(side * PIVOT_X + x, PIVOT_Y + y, PIVOT_Z + z)
			.rotateYXZ(yaw * Mth.DEG_TO_RAD, pitch * Mth.DEG_TO_RAD, roll * Mth.DEG_TO_RAD).translate(-side * PIVOT_X, -PIVOT_Y, -PIVOT_Z);
	}
}
