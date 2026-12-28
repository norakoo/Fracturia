package com.norako.fracturia.dimension.sift.structure;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Place les blocs d'un nid dans son propre repère, seulement dans la part du chunk en cours. L'entrée est toujours vers les z négatifs. */
record NestCanvas(WorldGenLevel level, BoundingBox chunk, BlockPos center, Direction front) {
	int localX(int dx, int dz) {
		return switch (front) {
			case SOUTH -> -dx;
			case EAST -> dz;
			case WEST -> -dz;
			default -> dx;
		};
	}

	int localZ(int dx, int dz) {
		return switch (front) {
			case SOUTH -> -dz;
			case EAST -> -dx;
			case WEST -> dx;
			default -> dz;
		};
	}

	private BlockPos at(int x, int y, int z) {
		return switch (front) {
			case SOUTH -> center.offset(-x, y, -z);
			case EAST -> center.offset(-z, y, x);
			case WEST -> center.offset(z, y, -x);
			default -> center.offset(x, y, z);
		};
	}

	void set(int x, int y, int z, Block block) {
		BlockPos pos = at(x, y, z);
		if (chunk.isInside(pos)) {
			level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	void set(double x, double y, double z, Block block) {
		set(Mth.floor(x), Mth.floor(y), Mth.floor(z), block);
	}

	void box(int x, int y, int z, int width, int height, int depth, Block block) {
		for (int dx = 0; dx < width; dx++) {
			for (int dy = 0; dy < height; dy++) {
				for (int dz = 0; dz < depth; dz++) {
					set(x + dx, y + dy, z + dz, block);
				}
			}
		}
	}

	void clear(int x, int y, int z) {
		BlockPos pos = at(x, y, z);
		if (chunk.isInside(pos) && !level.getBlockState(pos).isAir()) {
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	/** Comble un vide sans toucher à la roche déjà en place. */
	void support(int x, int y, int z, Block block) {
		BlockPos pos = at(x, y, z);
		if (chunk.isInside(pos) && (level.getBlockState(pos).isAir() || !level.getFluidState(pos).isEmpty())) {
			level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	/**
	 * Première hauteur, en montant depuis y, où il y a de la roche. Si rien n'est trouvé avant limit, ou hors du chunk en cours,
	 * renvoie -1.
	 */
	int ceiling(int x, int y, int z, int limit) {
		for (int up = y; up < limit; up++) {
			BlockPos pos = at(x, up, z);
			if (!chunk.isInside(pos)) {
				return -1;
			}
			if (level.getBlockState(pos).isCollisionShapeFullBlock(level, pos)) {
				return up;
			}
		}
		return -1;
	}

	/** Bouche seulement ce qui coule. */
	void seal(int x, int y, int z, Block block) {
		BlockPos pos = at(x, y, z);
		if (chunk.isInside(pos) && !level.getFluidState(pos).isEmpty()) {
			level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	/** Décroche ce qui pousse sur les murs là où il n'y a plus de mur. La position est celle du monde, même hors du chunk. */
	void mend(BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.getBlock() instanceof MultifaceBlock) {
			level.setBlock(pos, Block.updateFromNeighbourShapes(state, level, pos), Block.UPDATE_CLIENTS);
		}
	}

	/** Pose un décor là où il n'y a rien. */
	void grow(int x, int y, int z, Block block) {
		BlockPos pos = at(x, y, z);
		if (chunk.isInside(pos) && level.getBlockState(pos).isAir()) {
			level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS);
		}
	}
}
