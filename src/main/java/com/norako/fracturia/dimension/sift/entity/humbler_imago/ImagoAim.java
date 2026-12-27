package com.norako.fracturia.dimension.sift.entity.humbler_imago;

import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

/**
 * Une façon de porter une attaque : il ne tourne pas ses pattes, il choisit l'animation qui frappe le plus près de sa cible.
 *
 * @param animation nom de l'animation
 * @param angle     direction de l'attaque, en degrés depuis l'avant, positive vers sa droite
 * @param distance  distance au centre du trou, en blocs
 */
public record ImagoAim(String animation, float angle, double distance) {
	/** Au-delà de cette distance, il frappe avec la patte tendue. */
	private static final double FAR = 10.3;

	static final List<ImagoAim> IMPACTS = impacts();
	static final List<ImagoAim> FLICKS = sweeps("flick", 12.0);
	static final List<ImagoAim> SPRAYS = sweeps("toxic", 0.0);

	private static List<ImagoAim> impacts() {
		List<ImagoAim> aims = new ArrayList<>();
		String[] sides = {"front", "side", "far_side"};
		float[] angles = {12.0F, 32.0F, 54.0F};
		for (int i = 0; i < sides.length; i++) {
			aims.add(new ImagoAim("impact_left_" + sides[i] + "_near", -angles[i], 8.25));
			aims.add(new ImagoAim("impact_left_" + sides[i] + "_far", -angles[i], 12.25));
			aims.add(new ImagoAim("impact_right_" + sides[i] + "_near", angles[i], 8.25));
			aims.add(new ImagoAim("impact_right_" + sides[i] + "_far", angles[i], 12.25));
		}
		return List.copyOf(aims);
	}

	private static List<ImagoAim> sweeps(String name, double distance) {
		return List.of(new ImagoAim(name + "_front", 0.0F, distance), new ImagoAim(name + "_left", -38.0F, distance), new ImagoAim(name + "_right", 38.0F, distance));
	}

	/** Les façons de porter cette attaque, ou aucune si elle ne vise pas. */
	static List<ImagoAim> of(HumblerImagoAction action) {
		return switch (action) {
			case LIMB_IMPACT -> IMPACTS;
			case FLICK -> FLICKS;
			case TOXIC_SPRAY -> SPRAYS;
			default -> List.of();
		};
	}

	/** Celle qui convient le mieux à une cible à cet angle et à cette distance. */
	static int best(HumblerImagoAction action, float angle, double distance) {
		List<ImagoAim> aims = of(action);
		int best = 0;
		float least = Float.MAX_VALUE;
		for (int i = 0; i < aims.size(); i++) {
			ImagoAim aim = aims.get(i);
			boolean reach = action != HumblerImagoAction.LIMB_IMPACT || aim.distance > FAR == distance > FAR;
			float miss = Mth.abs(aim.angle - angle) + (reach ? 0.0F : 360.0F);
			if (miss < least) {
				least = miss;
				best = i;
			}
		}
		return best;
	}
}
