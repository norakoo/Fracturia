package com.norako.fracturia.dimension.sift.worldgen;

import com.norako.fracturia.registry.FracturiaBlocks;
import com.norako.fracturia.registry.FracturiaFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Outils communs aux formes rocheuses du Sift : relief en petites colonnes et mousse au sommet.
 */
final class SiftRock {
	/** Un décor ne peut pas déborder plus loin que les chunks voisins. */
	static final int MAX_REACH = 15;
	/** Côté des petites colonnes qui donnent leur relief aux parois. */
	private static final int FACET = 2;

	/** À partir de cette profondeur sous le terrain, on est dans une grotte. */
	private static final int CAVE_DEPTH = 6;

	private SiftRock() {
	}

	/** Une valeur au hasard par petite colonne, entre 0 et max. */
	static float[][] facets(RandomSource random, float max) {
		int size = (MAX_REACH * 2 + 1) / FACET + 1;
		float[][] facets = new float[size][size];
		for (float[] row : facets) {
			for (int i = 0; i < size; i++) {
				row[i] = random.nextFloat() * max;
			}
		}
		return facets;
	}

	static float facet(float[][] facets, int dx, int dz) {
		return facets[(dx + MAX_REACH) / FACET][(dz + MAX_REACH) / FACET];
	}

	/** Première couche d'air au-dessus du terrain, sans compter les autres formes rocheuses. */
	static int ground(WorldGenLevel level, int x, int z) {
		return level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
	}

	/** Comme ground, mais sous terre : la première couche d'air au-dessus du sol de la grotte, à la hauteur donnée. */
	static int floor(WorldGenLevel level, int x, int y, int z) {
		int ground = ground(level, x, z);
		if (y > ground - CAVE_DEPTH) {
			return ground;
		}
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, y, z);
		while (level.getBlockState(pos.setY(y - 1)).isAir() && y > level.getMinY() + 1) {
			y--;
		}
		return y;
	}

	/** Pose une source d'ichor. Elle coulera dès que la zone est chargée si un autre décor a ouvert le bord du bassin. */
	static void pourIchor(WorldGenLevel level, BlockPos pos) {
		level.setBlock(pos, FracturiaBlocks.ICHOR.defaultBlockState(), 2);
		level.scheduleTick(pos.immutable(), FracturiaFluids.ICHOR, 0);
	}

	/** Vrai si le sol est à peu près plat dans un cercle : une forme posée là ne pendra pas dans le vide. */
	static boolean isSteady(WorldGenLevel level, BlockPos center, float reach, int maxSlope) {
		int ground = ground(level, center.getX(), center.getZ());
		for (int n = 0; n < 8; n++) {
			int dx = Math.round(Mth.cos(n * Mth.PI / 4.0F) * reach);
			int dz = Math.round(Mth.sin(n * Mth.PI / 4.0F) * reach);
			if (Math.abs(ground(level, center.getX() + dx, center.getZ() + dz) - ground) > maxSlope) {
				return false;
			}
		}
		return true;
	}

	/** Remplit une colonne de roche. Le sommet est couvert de mousse s'il est à l'air libre. */
	static void fill(WorldGenLevel level, int x, int z, int bottom, int top) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, bottom, z);
		for (int y = bottom; y <= top; y++) {
			pos.setY(y);
			if (y < top || !level.getBlockState(pos).is(FracturiaBlocks.ECHORITE)) {
				boolean open = y == top && level.getBlockState(pos.above()).isAir();
				level.setBlock(pos, (open ? FracturiaBlocks.DREAMMOSS : FracturiaBlocks.ECHORITE).defaultBlockState(), 2);
			}
		}
		pos.setY(bottom - 1);
		if (level.getBlockState(pos).is(FracturiaBlocks.DREAMMOSS)) {
			level.setBlock(pos, FracturiaBlocks.ECHORITE.defaultBlockState(), 2);
		}
	}
}
