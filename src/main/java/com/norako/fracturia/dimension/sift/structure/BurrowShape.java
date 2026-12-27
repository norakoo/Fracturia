package com.norako.fracturia.dimension.sift.structure;

import net.minecraft.util.Mth;

/**
 * Les formes du terrier de l'Humbler Imago : calculées point par point, sans mémoire, pour que chaque chunk dessine sa part
 * et que tout se raccorde. Le trou est en 0, 0 et l'entrée vers les z négatifs.
 */
final class BurrowShape {
	/** Rayon de l'arène, et distance au centre où la pente rejoint le désert. */
	static final double ARENA_RADIUS = 34.0;
	static final int REACH = 53;
	static final double HOLE_RADIUS = 5.5;
	static final int HOLE_DEPTH = 16;
	/** Distance du trou à l'autel, posé près de l'entrée. */
	static final int ALTAR_DISTANCE = 28;

	/** Profil de la paroi, depuis le bord de l'arène : distances, puis hauteurs. */
	private static final double[] WALL_AT = {0.0, 1.2, 3.5, 6.0};
	private static final double[] WALL_HEIGHT = {1.5, 5.5, 9.0, 10.0};
	/** Au-delà de la paroi, la pente rejoint le terrain sur cette distance. */
	private static final double BLEND = 10.0;

	private static final double ENTRANCE_HALF_WIDTH = 2.7;
	private static final double ENTRANCE_START = 32.0;
	private static final double ENTRANCE_SLOPE = 0.55;

	private final long seed;

	BurrowShape(long seed) {
		this.seed = seed;
	}

	/** Un bruit doux, entre -1 et 1, dont les bosses mesurent à peu près size blocs. */
	double noise(double x, double z, double size, int layer) {
		double gridX = x / size;
		double gridZ = z / size;
		int cellX = Mth.floor(gridX);
		int cellZ = Mth.floor(gridZ);
		double partX = Mth.smoothstep((float) (gridX - cellX));
		double partZ = Mth.smoothstep((float) (gridZ - cellZ));
		return Mth.lerp2(partX, partZ, value(cellX, cellZ, layer), value(cellX + 1, cellZ, layer), value(cellX, cellZ + 1, layer), value(cellX + 1, cellZ + 1, layer));
	}

	/** Un nombre au hasard entre -1 et 1, toujours le même pour la même case. */
	double value(int x, int z, int layer) {
		long mixed = seed + x * 341873128712L + z * 132897987541L + layer * 42317861L;
		mixed = (mixed ^ mixed >>> 30) * 0xBF58476D1CE4E5B9L;
		mixed = (mixed ^ mixed >>> 27) * 0x94D049BB133111EBL;
		return ((mixed ^ mixed >>> 31) >>> 40) / (double) (1L << 23) - 1.0;
	}

	/** Le bord de l'arène n'est pas un cercle parfait. */
	double arenaEdge(double x, double z) {
		double angle = Mth.atan2(z, x);
		return ARENA_RADIUS + Math.sin(3.0 * angle + 1.0) + 0.8 * Math.sin(7.0 * angle) + 0.6 * noise(x, z, 2.5, 1);
	}

	boolean isHole(double x, double z) {
		return Math.sqrt(x * x + z * z) < HOLE_RADIUS + 0.45 * noise(x, z, 2.0, 2);
	}

	/**
	 * Hauteur du sol au-dessus de l'arène, hors de celle-ci.
	 *
	 * @param beyond  distance au bord de l'arène
	 * @param terrain hauteur du désert à cet endroit
	 */
	double ground(double x, double z, double beyond, double terrain) {
		int last = WALL_AT.length - 1;
		double bumps = 0.8 * noise(x, z, 2.0, 3);
		if (beyond >= WALL_AT[last]) {
			double way = Mth.smoothstep((float) Mth.clamp((beyond - WALL_AT[last]) / BLEND, 0.0, 1.0));
			return Mth.lerp(way, WALL_HEIGHT[last] + bumps, terrain);
		}
		for (int i = 1; i <= last; i++) {
			if (beyond < WALL_AT[i]) {
				return Mth.lerp((beyond - WALL_AT[i - 1]) / (WALL_AT[i] - WALL_AT[i - 1]), WALL_HEIGHT[i - 1], WALL_HEIGHT[i]) + bumps;
			}
		}
		return WALL_HEIGHT[last];
	}

	/** Vrai dans le chemin creux qui descend vers l'arène. */
	boolean isEntrance(double x, double z) {
		return z < -ENTRANCE_START && Math.abs(x + 1.5 * Math.sin((z + ENTRANCE_START) / 5.0)) < ENTRANCE_HALF_WIDTH;
	}

	/** Hauteur du sol de l'entrée au-dessus de l'arène. */
	int entranceFloor(double z) {
		return Math.max(0, Mth.floor((-z - ENTRANCE_START - 3.0) * ENTRANCE_SLOPE));
	}
}
