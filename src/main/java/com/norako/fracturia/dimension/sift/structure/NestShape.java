package com.norako.fracturia.dimension.sift.structure;

import net.minecraft.util.Mth;

/**
 * Les formes du Sculker nest, calculées point par point pour que chaque chunk dessine sa part et que tout se raccorde.
 * Le milieu de l'arène est en 0, 0, le trône vers les z positifs et l'entrée vers les z négatifs.
 */
final class NestShape {
	static final double ARENA_RADIUS = 32.0;
	/** Distance au milieu où la pente a rejoint le terrain. */
	static final int REACH = 54;
	/** La voûte de la version sous terre. */
	static final int DOME_HEIGHT = 34;
	private static final double DOME_RADIUS = 41.0;
	private static final double DOME_TOP = 31.0;

	/** Profil du bord, depuis l'arène : distances, puis hauteurs. */
	private static final double[] EDGE_AT = {0.0, 1.5, 4.0};
	private static final double[] EDGE_HEIGHT = {1.0, 3.2, 4.2};
	/** Au-delà, la pente rejoint le terrain sur cette distance. */
	private static final double BLEND = 16.0;

	private static final double ENTRANCE_HALF_WIDTH = 3.2;
	private static final double ENTRANCE_START = 26.0;
	private static final double ENTRANCE_SLOPE = 0.5;

	private final BurrowShape noise;

	NestShape(long seed) {
		noise = new BurrowShape(seed);
	}

	/** Un bruit doux, entre -1 et 1, dont les bosses mesurent à peu près size blocs. */
	double noise(double x, double z, double size, int layer) {
		return noise.noise(x, z, size, layer);
	}

	/** Distance au bord de l'arène, qui n'est pas un cercle parfait. Négative à l'intérieur. */
	double beyond(double x, double z) {
		double angle = Mth.atan2(z, x);
		return Math.sqrt(x * x + z * z) - (ARENA_RADIUS + Math.sin(3.0 * angle + 1.0) + 0.6 * Math.sin(7.0 * angle) + 0.7 * noise(x, z, 2.5, 1));
	}

	/**
	 * Hauteur du sol au-dessus de l'arène, hors de celle-ci.
	 *
	 * @param terrain hauteur du terrain à cet endroit
	 */
	double ground(double x, double z, double beyond, double terrain) {
		double bumps = 0.9 * noise(x, z, 6.0, 2) + 0.5 * noise(x, z, 2.0, 3);
		int last = EDGE_AT.length - 1;
		if (beyond >= EDGE_AT[last]) {
			double way = Mth.smoothstep((float) Mth.clamp((beyond - EDGE_AT[last]) / BLEND, 0.0, 1.0));
			return Mth.lerp(way, EDGE_HEIGHT[last] + bumps, terrain);
		}
		int i = beyond < EDGE_AT[1] ? 1 : 2;
		return Mth.lerp((beyond - EDGE_AT[i - 1]) / (EDGE_AT[i] - EDGE_AT[i - 1]), EDGE_HEIGHT[i - 1], EDGE_HEIGHT[i]) + bumps;
	}

	/** Le sculk déborde de l'arène, par taches de plus en plus rares. */
	boolean isSculk(double x, double z, double beyond) {
		return beyond < 1.5 || 1.6 * noise(x, z, 5.0, 4) + 0.8 * noise(x, z, 2.0, 5) > beyond * 0.24 - 0.6;
	}

	/** Quelques taches de terre dans le sculk de l'arène. */
	boolean isBare(double x, double z) {
		return noise(x, z, 3.0, 6) + 0.4 * noise(x, z, 6.0, 7) > 0.72;
	}

	/** Hauteur de la voûte, ou un nombre négatif hors de la salle. */
	double dome(double x, double z) {
		double away = Math.sqrt(x * x + z * z) / (DOME_RADIUS + 1.5 * noise(x, z, 9.0, 8));
		return away >= 1.0 ? -1.0 : DOME_TOP * Math.sqrt(1.0 - away * away * away * away) + 1.4 * noise(x, z, 3.0, 9);
	}

	/** Vrai sur le chemin qui mène à l'arène. */
	boolean isEntrance(double x, double z) {
		return z < -ENTRANCE_START && Math.abs(x + 1.2 * Math.sin(z / 5.0)) < ENTRANCE_HALF_WIDTH;
	}

	/** De combien l'entrée peut monter ou descendre, à cette distance. */
	int entranceClimb(double z) {
		return Math.max(0, Mth.floor((-z - ARENA_RADIUS - 2.0) * ENTRANCE_SLOPE));
	}
}
