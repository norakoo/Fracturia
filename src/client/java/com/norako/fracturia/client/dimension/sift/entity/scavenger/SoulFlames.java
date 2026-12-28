package com.norako.fracturia.client.dimension.sift.entity.scavenger;

import com.norako.fracturia.client.dimension.sift.entity.harmonizer.LightShapes;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Vector3f;

/** Dessine ce que le Scavenger fait de ses âmes : des flammes et des orbes. Les mesures sont en blocs, les âges en ticks. */
final class SoulFlames {
	/** Les étages d'une flamme : hauteur du centre et du bloc, en part de la flamme, puis largeur en blocs. */
	private static final float[] CENTERS = {0.22F, 0.55F, 0.86F};
	private static final float[] HEIGHTS = {0.45F, 0.4F, 0.34F};
	private static final float[] WIDTHS = {0.21F, 0.155F, 0.095F};
	private static final float[] LEANS = {0.0F, 0.6F, 1.4F};

	private static final int ORBITERS = 6;

	private SoulFlames() {
	}

	/** Une flamme de cubes qui vacille, sombre au pied et pâle au sommet. */
	static void flame(LightShapes shapes, LightShapes halo, Vector3f foot, float height, float age, int index) {
		float tall = height * (0.72F + 0.28F * Mth.sin(age * 0.85F + index * 2.1F) + 0.18F * Mth.sin(age * 1.45F + index * 5.0F));
		if (tall < 0.04F) {
			return;
		}
		Vector3f sway = new Vector3f(Mth.sin(age * 0.45F + index), 0.0F, Mth.cos(age * 0.4F + index * 1.7F)).mul(0.1F * tall);
		int[] colors = {
			mix(0.55F, ScavengerColors.DEEP, ScavengerColors.FLAME),
			mix(random(index), ScavengerColors.FLAME, ScavengerColors.CYAN),
			mix(random(index + 50), ScavengerColors.WATER, ScavengerColors.MINT)
		};
		for (int stage = 0; stage < CENTERS.length; stage++) {
			Vector3f center = new Vector3f(sway).mul(LEANS[stage]).add(0.0F, tall * CENTERS[stage], 0.0F).add(foot);
			float turn = random(index + 100) * Mth.HALF_PI + (stage == 0 ? 0.0F : 0.5F * Mth.sin(age * 0.35F + index));
			Matrix3f box = new Matrix3f().rotateY(turn).scale(WIDTHS[stage] / 2.0F, tall * HEIGHTS[stage] / 2.0F, WIDTHS[stage] / 2.0F);
			shapes.box(false, center, box.getColumn(0, new Vector3f()), box.getColumn(1, new Vector3f()), box.getColumn(2, new Vector3f()), colors[stage], 1.0F);
		}
		halo.box(true, new Vector3f(0.0F, tall * 0.55F, 0.0F).add(foot), new Vector3f(0.145F, 0.0F, 0.0F), new Vector3f(0.0F, tall * 0.55F, 0.0F), new Vector3f(0.0F, 0.0F, 0.145F),
			ScavengerColors.CYAN, 0.12F);
	}

	/** Un projectile d'âme : un cœur clair, et des éclats d'or et d'eau qui tournent autour. */
	static void orb(LightShapes shapes, LightShapes halo, Vector3f center, float radius, float age) {
		if (radius < 0.02F) {
			return;
		}
		shapes.cube(false, center, 1.25F * radius, age * 0.25F, ScavengerColors.WHITE, 1.0F);
		halo.ball(center, 1.5F * radius, ScavengerColors.CYAN, 0.75F);
		halo.ball(center, 2.6F * radius, ScavengerColors.FLAME, 0.3F);
		for (int i = 0; i < ORBITERS; i++) {
			float angle = Mth.TWO_PI * i / ORBITERS + age * 0.6F;
			Vector3f at = new Vector3f(Mth.cos(angle), 0.0F, Mth.sin(angle)).mul(1.45F * radius).rotateZ(i % 2 == 0 ? -0.7F : 0.7F).rotateX(0.6F * Mth.sin(age * 0.2F)).add(center);
			shapes.cube(false, at, 0.42F * radius, age * 0.35F + i, i % 2 == 0 ? ScavengerColors.GOLD : ScavengerColors.MINT, 1.0F);
		}
	}

	static int mix(float part, int from, int to) {
		return ARGB.srgbLerp(Mth.clamp(part, 0.0F, 1.0F), ARGB.opaque(from), ARGB.opaque(to));
	}

	/** Un nombre entre 0 et 1, toujours le même pour le même indice. */
	static float random(int index) {
		return Mth.frac(Mth.abs(Mth.sin(index * 12.9898F) * 437.585F));
	}
}
