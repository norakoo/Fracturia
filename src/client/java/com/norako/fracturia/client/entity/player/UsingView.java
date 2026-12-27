package com.norako.fracturia.client.entity.player;

import static com.norako.fracturia.client.entity.player.Curve.key;
import static com.norako.fracturia.client.entity.player.Curve.smooth;

import java.util.Optional;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.KineticWeapon;
import org.joml.Vector3d;
import org.jspecify.annotations.Nullable;

/**
 * Ce qu'il utilise, vu par ses yeux : manger, boire, souffler dans une corne, brosser, charger à la lance. Mêmes poses que dans
 * {@link WieldView}.
 */
final class UsingView {
	/** Il porte la nourriture à sa bouche, puis croque et la ramène un peu, sans fin. */
	private static final double EAT_RAISED = 0.3;
	private static final double BITE = 0.4;
	private static final Curve EAT = Curve.of(key(0, 0.47, -0.5, -0.88, 0, 65, 0, -0.42, -0.9), key(0.16, 0.38, -0.44, -0.86, 8, 72, -0.6, -0.2, -0.8), key(EAT_RAISED, 0.25, -0.44, -0.94, 14, 82, -0.95, 0, -0.35));
	private static final Curve CHEW = Curve.of(key(0, 0.25, -0.44, -0.94, 14, 82, -0.95, 0, -0.35), key(0.13, 0.16, -0.36, -0.8, 18, 104, -0.97, 0.05, -0.25), key(0.19, 0.16, -0.385, -0.8, 10, 100, -0.97, 0.05, -0.25),
		key(BITE, 0.25, -0.44, -0.94, 14, 82, -0.95, 0, -0.35));

	/** Il lève la bouteille et la renverse peu à peu. */
	private static final Curve DRINK = Curve.of(key(0, 0.47, -0.5, -0.88, 0, 65, 0, -0.42, -0.9), key(0.18, 0.34, -0.42, -0.86, 6, 82, -0.7, -0.1, -0.7), key(0.4, 0.16, -0.31, -0.88, 0, 118, -1, 0, -0.1),
		key(1.5, 0.13, -0.19, -0.9, -6, 148, -1, 0, 0));
	private static final double GULP = 0.36;

	/** Il inspire en la levant, puis souffle. Instants de {@link ToolGestures#HORN}. */
	private static final Curve HORN = Curve.of(key(0.3, 0.47, -0.5, -0.88, 0, 65, 0, -0.42, -0.9), key(0.7, 0.3, -0.52, -0.8, 6, 76, -0.3, 0.05, -0.9), key(0.95, 0.07, -0.42, -0.86, 8, 78, -0.45, 0.2, -0.88),
		key(1.55, 0.02, -0.38, -0.88, 10, 70, -0.55, 0.3, -0.8), key(2.1, 0.09, -0.4, -0.87, 4, 74, -0.36, 0.24, -0.9));

	/** Le pinceau va et vient devant lui, le poignet en avance sur la main. Instants de {@link ToolGestures#BRUSH}. */
	private static final double STROKE = 0.5125;
	private static final double BRUSH_START = 0.42;
	private static final double[] BRUSH_REST = {0.46, -0.49, -0.88, 3, 108, -0.24, 0.33, -0.92};
	private static final Curve BRUSH = Curve.of(key(0, 0.36, -0.36, -0.98, -26, 34, -0.88, -0.42, 0.3), key(0.12, 0.27, -0.33, -1.06, -6, 24, -0.88, -0.42, 0.3), key(0.25, 0.1, -0.35, -1.02, 40, 32, -0.88, -0.42, 0.3),
		key(0.37, 0.18, -0.32, -1.06, 24, 24, -0.88, -0.42, 0.3), key(STROKE, 0.36, -0.36, -0.98, -26, 34, -0.88, -0.42, 0.3));

	/** La lance : au repos, calée sous le bras, puis fatiguée, puis baissée. */
	private static final double[] LANCE_REST = {0.5, -0.54, -0.88, 2, 67, 0, -0.39, -0.92};
	private static final double[] COUCHED = {0.34, -0.33, -0.74, 7, 5, 0, -1, 0};
	private static final double[] TIRED = {0.37, -0.38, -0.72, 4, 1, 0, -1, 0};
	private static final double[] SPENT = {0.42, -0.46, -0.76, 3, -10, 0, -1, 0};

	private static final Vector3d FINGERS = new Vector3d(0.03, -0.03, 0.07);

	private UsingView() {
	}

	/** @return null si ce geste n'est pas l'un des siens */
	static @Nullable ItemView at(Gesture gesture, ItemStack item, double time, boolean left) {
		if (gesture == HandGestures.EAT) {
			return inFront(time < EAT_RAISED ? EAT.at(time) : CHEW.at((time - EAT_RAISED) % BITE), smooth(time, 0, EAT_RAISED), left);
		}
		if (gesture == HandGestures.DRINK) {
			double[] pose = DRINK.at(time);
			double gulp = smooth(time, 0.4, 0.55) * Math.sin(2 * Math.PI * time / GULP);
			pose[1] += 0.008 * gulp;
			pose[4] += 2.5 * gulp;
			return inFront(pose, smooth(time, 0, 0.3), left);
		}
		if (gesture == ToolGestures.HORN) {
			double[] pose = HORN.at(time);
			double blow = smooth(time, 0.9, 1);
			pose[0] += 0.0025 * blow * Math.sin(time * 88);
			pose[1] += 0.0025 * blow * Math.sin(time * 71);
			return WieldView.view(pose, left);
		}
		if (gesture == ToolGestures.BRUSH) {
			double[] stroke = BRUSH.at(time < BRUSH_START ? 0 : (time - BRUSH_START) % STROKE);
			return WieldView.view(mix(BRUSH_REST, stroke, smooth(time, 0.1, BRUSH_START)), left);
		}
		return gesture == WeaponGestures.SPEAR_CHARGE ? WieldView.beside(WieldView.view(charge(item, time * 20), false), left) : null;
	}

	/** Ses doigts passent devant ce qu'il porte à sa bouche. */
	private static ItemView inFront(double[] pose, double amount, boolean left) {
		ItemView view = WieldView.view(pose, false);
		view.under().fma(amount, FINGERS);
		return left ? view.mirror() : view;
	}

	/** Comme dans le jeu, la lance dit ce qu'il lui reste de force : elle tremble quand elle ne désarçonne plus, puis baisse quand elle ne repousse plus. */
	private static double[] charge(ItemStack item, double ticks) {
		KineticWeapon weapon = item.get(DataComponents.KINETIC_WEAPON);
		if (weapon == null) {
			return LANCE_REST;
		}
		int ready = weapon.delayTicks();
		double tiring = ready + lasts(weapon.dismountConditions());
		double spent = ready + lasts(weapon.knockbackConditions());
		double over = ready + lasts(weapon.damageConditions());
		double raised = smooth(ticks, 0, ready);
		double settled = Math.sin(Math.PI * smooth(ticks, 0.6 * ready, ready + 5));
		double tired = smooth(ticks, tiring - 20, tiring);
		double[] pose = mix(mix(mix(LANCE_REST, COUCHED, raised), TIRED, tired), SPENT, smooth(ticks, spent - 20, spent));
		pose[2] -= 0.07 * settled;
		double shake = raised * (0.15 + tired);
		pose[0] += 0.004 * shake * Math.sin(ticks * 0.9);
		pose[1] += 0.005 * shake * Math.sin(ticks * 1.7);
		pose[3] += 1.6 * shake * Math.sin(ticks * 0.55);
		pose[4] += 1.2 * shake * Math.sin(ticks * 1.3);
		return mix(pose, LANCE_REST, smooth(ticks, over - 6, over));
	}

	private static int lasts(Optional<KineticWeapon.Condition> condition) {
		return condition.map(KineticWeapon.Condition::maxDurationTicks).orElse(0);
	}

	private static double[] mix(double[] from, double[] to, double amount) {
		double[] mixed = new double[from.length];
		for (int i = 0; i < from.length; i++) {
			mixed[i] = from[i] + (to[i] - from[i]) * amount;
		}
		return mixed;
	}
}
