package com.norako.fracturia.dimension.sift.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.norako.fracturia.registry.FracturiaBlocks;
import com.norako.fracturia.registry.FracturiaDimensions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/**
 * Les étangs des Ichor Ponds : une grande nappe découpée par des îlots et des langues de croûte blanche.
 * La forme ne dépend que des coordonnées, pour continuer sans couture d'un chunk à l'autre.
 */
public record SiftPondsFeature(int surface) implements Feature {
	public static final MapCodec<SiftPondsFeature> CODEC = RecordCodecBuilder.mapCodec(
		i -> i.group(Codec.INT.fieldOf("surface").forGetter(SiftPondsFeature::surface)).apply(i, SiftPondsFeature::new)
	);
	private static final int CHUNK = 16;
	private static final int BIOME_MARGIN = 6;
	/** Écart accepté entre le terrain et la surface de l'ichor. */
	private static final int MAX_GAP = 4;
	private static final SimplexNoise SHAPE = new SimplexNoise(RandomSource.create(2801L));

	@Override
	public MapCodec<SiftPondsFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
		int startX = origin.getX() & -CHUNK;
		int startZ = origin.getZ() & -CHUNK;
		// Un bloc de plus de chaque côté, pour connaître les colonnes voisines.
		float[][] depth = new float[CHUNK + 2][CHUNK + 2];
		boolean any = false;
		for (int dx = 0; dx < CHUNK + 2; dx++) {
			for (int dz = 0; dz < CHUNK + 2; dz++) {
				depth[dx][dz] = pond(level, startX + dx - 1, startZ + dz - 1);
				any |= depth[dx][dz] > 0.0F;
			}
		}
		for (int dx = 1; dx <= CHUNK; dx++) {
			for (int dz = 1; dz <= CHUNK; dz++) {
				int x = startX + dx - 1;
				int z = startZ + dz - 1;
				if (depth[dx][dz] > 0.0F) {
					dig(level, x, z, 1 + Math.min(4, (int) (depth[dx][dz] * 9.0F)));
				} else if (depth[dx][dz] > -0.16F - 0.1F * random.nextFloat()) {
					crust(level, x, z, touches(depth, dx, dz));
				} else if (touches(depth, dx, dz)) {
					crust(level, x, z, true);
				}
			}
		}
		return any;
	}

	private static boolean touches(float[][] depth, int dx, int dz) {
		for (Direction side : Direction.Plane.HORIZONTAL) {
			if (depth[dx + side.getStepX()][dz + side.getStepZ()] > 0.0F) {
				return true;
			}
		}
		return false;
	}

	/** Positif dans l'ichor, un peu négatif sur les berges, -1 hors du biome ou sur les hauteurs. */
	private float pond(WorldGenLevel level, int x, int z) {
		if (Math.abs(SiftRock.ground(level, x, z) - this.surface) > MAX_GAP) {
			return -1.0F;
		}
		for (Direction side : Direction.Plane.HORIZONTAL) {
			BlockPos near = new BlockPos(x + side.getStepX() * BIOME_MARGIN, this.surface, z + side.getStepZ() * BIOME_MARGIN);
			if (!level.getBiome(near).is(FracturiaDimensions.ICHOR_PONDS)) {
				return -1.0F;
			}
		}
		double wide = SHAPE.get(x / 58.0, z / 58.0);
		double isles = SHAPE.get(x / 17.0 + 400.0, z / 17.0);
		double ragged = SHAPE.get(x / 6.0, z / 6.0 + 900.0);
		return (float) (0.13 + wide * 0.55 - Math.max(0.0, isles - 0.15) * 1.1 + ragged * 0.07);
	}

	private void dig(WorldGenLevel level, int x, int z, int depth) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, 0, z);
		for (int y = Math.max(SiftRock.ground(level, x, z), this.surface) + 1; y >= this.surface; y--) {
			level.setBlock(pos.setY(y), Blocks.AIR.defaultBlockState(), 2);
		}
		for (int n = 1; n <= depth; n++) {
			level.setBlock(pos.setY(this.surface - n), FracturiaBlocks.ICHOR.defaultBlockState(), 2);
		}
		for (int n = depth + 1; n <= MAX_GAP + 2; n++) {
			level.setBlock(pos.setY(this.surface - n), (n == depth + 1 ? FracturiaBlocks.ICHOR_CRUST : FracturiaBlocks.TIDESTONE).defaultBlockState(), 2);
		}
	}

	/** Les berges sont blanches, et assez hautes pour retenir l'ichor. */
	private void crust(WorldGenLevel level, int x, int z, boolean shore) {
		int ground = SiftRock.ground(level, x, z);
		int top = shore ? this.surface : Math.min(Math.max(ground, this.surface), this.surface + 1);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, 0, z);
		if (ground - this.surface > 2) {
			// Une falaise : elle reste entière, on bouche seulement les trous sous la surface.
			for (int y = this.surface - 1; shore && y >= this.surface - MAX_GAP - 2; y--) {
				if (!level.getBlockState(pos.setY(y)).isSolidRender()) {
					level.setBlock(pos, FracturiaBlocks.TIDESTONE.defaultBlockState(), 2);
				}
			}
			return;
		}
		for (int y = ground; y >= top; y--) {
			level.setBlock(pos.setY(y), Blocks.AIR.defaultBlockState(), 2);
		}
		for (int y = top - 1; y >= this.surface - MAX_GAP - 2; y--) {
			level.setBlock(pos.setY(y), (y >= top - 2 ? FracturiaBlocks.ICHOR_CRUST : FracturiaBlocks.TIDESTONE).defaultBlockState(), 2);
		}
	}
}
