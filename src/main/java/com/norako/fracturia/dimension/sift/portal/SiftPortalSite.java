package com.norako.fracturia.dimension.sift.portal;

import com.norako.fracturia.registry.FracturiaDimensions;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.QuartPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;

/**
 * Trouve la place du portail du Sift : un endroit plat, bien à l'intérieur du Singer's Meadow le plus proche.
 *
 * @param base  première couche d'air, au milieu de la façade de la tête
 * @param front le côté que la tête regarde
 */
record SiftPortalSite(BlockPos base, Direction front) {
	private static final int STEP = 32;
	private static final int RANGE = 3200;
	/** Le biome doit s'étendre au moins jusque-là autour de la tête. */
	private static final int MARGIN = 32;
	/** Hauteur où lire le biome : plus bas, on tomberait sur celui des grottes. */
	private static final int SURFACE = 96;
	/** Le terrain est mesuré sur une grille de 5 points de côté. */
	private static final int GRID = 12;
	private static final int GRID_REACH = 2;
	/** Écart de hauteur sous la tête : le premier endroit aussi plat est gardé. */
	private static final int FLAT = 4;
	/** Au-delà de ce nombre d'endroits mesurés, on garde le plus plat. */
	private static final int MAX_MEASURED = 64;
	/** Distance jusqu'à laquelle la vue doit être dégagée devant la tête. */
	private static final int VIEW = 40;
	/** Écart gardé entre les têtes de deux Ancient Cities. */
	private static final double GATE_SPACING = 128.0;

	/** L'endroit choisi autour d'une colonne, ou rien s'il n'y a aucun Singer's Meadow assez grand à portée. */
	static @Nullable SiftPortalSite find(ServerLevel sift, BlockPos around, List<SiftGate> taken) {
		SiftPortalSite best = null;
		int bestSlope = Integer.MAX_VALUE;
		int measured = 0;
		for (int ring = 0; ring <= RANGE / STEP; ring++) {
			for (int dx = -ring; dx <= ring; dx++) {
				// Le bord du carré seulement : l'intérieur a déjà été vu.
				int stride = Math.abs(dx) == ring ? 1 : ring * 2;
				for (int dz = -ring; dz <= ring; dz += stride) {
					int x = around.getX() + dx * STEP;
					int z = around.getZ() + dz * STEP;
					if (!isInsideMeadow(sift, x, z) || isTaken(taken, x, z)) {
						continue;
					}
					int[] heights = heights(sift, x, z);
					int slope = heights[heights.length - 1] - heights[0];
					if (slope < bestSlope) {
						bestSlope = slope;
						int floor = heights[heights.length / 2];
						best = new SiftPortalSite(new BlockPos(x, floor, z), openSide(sift, x, z, floor));
					}
					if (slope <= FLAT || ++measured >= MAX_MEASURED) {
						return best;
					}
				}
			}
		}
		return best;
	}

	private static boolean isInsideMeadow(ServerLevel sift, int x, int z) {
		for (int dx = -MARGIN; dx <= MARGIN; dx += MARGIN) {
			for (int dz = -MARGIN; dz <= MARGIN; dz += MARGIN) {
				if (!sift.uncachedBiomeResolver().getNoiseBiome(QuartPos.fromBlock(x + dx), QuartPos.fromBlock(SURFACE), QuartPos.fromBlock(z + dz))
					.is(FracturiaDimensions.SINGERS_MEADOW)) {
					return false;
				}
			}
		}
		return true;
	}

	private static boolean isTaken(List<SiftGate> taken, int x, int z) {
		return taken.stream().anyMatch(gate -> gate.middle().subtract(x, gate.middle().y, z).horizontalDistance() < GATE_SPACING);
	}

	/** Les hauteurs du terrain sous la tête et son parvis, de la plus basse à la plus haute. */
	private static int[] heights(ServerLevel sift, int x, int z) {
		int side = GRID_REACH * 2 + 1;
		int[] heights = new int[side * side];
		for (int n = 0; n < heights.length; n++) {
			heights[n] = terrainHeight(sift, x + (n % side - GRID_REACH) * GRID, z + (n / side - GRID_REACH) * GRID);
		}
		Arrays.sort(heights);
		return heights;
	}

	/** Le côté où le terrain reste le plus proche de la hauteur du parvis. */
	private static Direction openSide(ServerLevel sift, int x, int z, int floor) {
		Direction open = Direction.SOUTH;
		int smallest = Integer.MAX_VALUE;
		for (Direction side : Direction.Plane.HORIZONTAL) {
			int gap = Math.abs(terrainHeight(sift, x + side.getStepX() * VIEW, z + side.getStepZ() * VIEW) - floor);
			if (gap < smallest) {
				smallest = gap;
				open = side;
			}
		}
		return open;
	}

	/** Première couche d'air du terrain naturel, sans créer le chunk. */
	private static int terrainHeight(ServerLevel sift, int x, int z) {
		return sift.getChunkSource().getGenerator()
			.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, sift, sift.getChunkSource().randomState());
	}
}
