package com.norako.fracturia.client.dimension.sift.entity.warden.effect;

import com.norako.fracturia.client.dimension.sift.entity.warden.effect.WardenSkeleton.Spot;
import com.norako.fracturia.dimension.sift.entity.warden.WardenMove;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** Le chemin exact d'une main pendant un mouvement. La traînée n'apparaît que là où la main va vite. */
final class ClawTrail {
	private static final int SAMPLES_PER_SECOND = 120;
	/** Durée de vie de la traînée, en secondes. */
	private static final float LIFE = 0.24F;
	/** Vitesses de la main, en blocs par seconde, où la traînée commence puis est entière. */
	private static final float SLOW = 9.0F;
	private static final float FAST = 20.0F;

	private final Vector3f[] wrist;
	private final Vector3f[] claw;
	private final float[] strength;

	/** Le coup part au tick {@code from} et finit au tick {@code to}. */
	ClawTrail(WardenMove move, boolean right, int from, int to) {
		AnimationDefinition animation = WardenSkeleton.animation(move);
		int count = (int) (move.seconds() * SAMPLES_PER_SECOND) + 1;
		wrist = new Vector3f[count];
		claw = new Vector3f[count];
		strength = new float[count];
		for (int i = 0; i < count; i++) {
			float seconds = (float) i / SAMPLES_PER_SECOND;
			wrist[i] = WardenSkeleton.find(animation, seconds, right ? Spot.RIGHT_WRIST : Spot.LEFT_WRIST);
			claw[i] = WardenSkeleton.find(animation, seconds, right ? Spot.RIGHT_CLAW : Spot.LEFT_CLAW);
		}
		for (int i = 0; i < count; i++) {
			int before = Math.max(0, i - 3);
			int after = Math.min(count - 1, i + 3);
			float speed = claw[before].distance(claw[after]) * SAMPLES_PER_SECOND / (after - before);
			float ticks = 20.0F * i / SAMPLES_PER_SECOND;
			strength[i] = ticks < from || ticks > to ? 0.0F : Mth.clamp((speed - SLOW) / (FAST - SLOW), 0.0F, 1.0F);
		}
	}

	void draw(EffectBrush brush, float seconds) {
		int now = Math.min((int) (seconds * SAMPLES_PER_SECOND), wrist.length - 1);
		int span = (int) (LIFE * SAMPLES_PER_SECOND);
		// Passé la fin du mouvement, la traînée continue de vieillir.
		float late = seconds * SAMPLES_PER_SECOND - now;
		for (int i = Math.max(1, now - span); i <= now; i++) {
			float age = (now - i + late) / span;
			float power = Math.min(strength[i], strength[i - 1]);
			if (power <= 0.0F || age >= 1.0F) {
				continue;
			}
			float older = Math.min(1.0F, age + 1.0F / span);
			brush.quad(claw[i], claw[i - 1], wrist[i - 1], wrist[i], age, older, 1.0F, 0.0F, power * Math.min(1.0F, (1.0F - age) * 2.5F));
		}
	}
}
