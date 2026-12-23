package com.norako.fracturia.dimension.sift.worldgen;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.norako.fracturia.registry.FracturiaBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.IntProviders;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/** Un puits rond creusé dans une terrasse de Lullaby Cave. Son bord est taillé en dents, comme un engrenage. */
public record SiftHallPitFeature(IntProvider radius, IntProvider depth) implements Feature {
	public static final MapCodec<SiftHallPitFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
		IntProviders.codec(3, 10).fieldOf("radius").forGetter(SiftHallPitFeature::radius),
		IntProviders.codec(4, 40).fieldOf("depth").forGetter(SiftHallPitFeature::depth)
	).apply(i, SiftHallPitFeature::new));
	/** Largeur du sol gardé autour du trou. */
	private static final int RIM = 2;
	/** Le sol peut monter ou descendre de ce nombre de blocs autour du puits. */
	private static final int SLOPE = 3;
	private static final int LOWEST = -54;
	private static final int TOOTH_HEIGHT = 2;

	@Override
	public MapCodec<SiftHallPitFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
		int radius = this.radius.sample(random);
		int depth = Math.min(this.depth.sample(random), origin.getY() - LOWEST);
		if (depth < 4 || !hasRoom(level, origin, radius + RIM, depth)) {
			return false;
		}
		int teeth = Math.round(radius * Mth.PI / 2.0F);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= radius; dz++) {
				float distance = Mth.sqrt(dx * dx + dz * dz);
				if (distance > radius + 0.4F) {
					continue;
				}
				boolean tooth = distance > radius - 1.0F && Mth.sin((float) Mth.atan2(dz, dx) * teeth) > 0.0F;
				int top = SLOPE;
				while (top > -SLOPE && level.getBlockState(pos.setWithOffset(origin, dx, top - 1, dz)).isAir()) {
					top--;
				}
				// Une dent garde les deux premiers blocs du sol, tout le reste est creusé.
				for (int y = tooth ? top - 1 - TOOTH_HEIGHT : top - 1; y >= -depth; y--) {
					level.setBlock(pos.setWithOffset(origin, dx, y, dz), Blocks.AIR.defaultBlockState(), 2);
				}
				level.setBlock(pos.setWithOffset(origin, dx, -depth - 1, dz), FracturiaBlocks.DREAMMOSS.defaultBlockState(), 2);
			}
		}
		return true;
	}

	/** Le sol doit être à peu près plat, libre, et la roche pleine sur toute la profondeur. */
	private static boolean hasRoom(WorldGenLevel level, BlockPos origin, int reach, int depth) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int dx = -reach; dx <= reach; dx++) {
			for (int dz = -reach; dz <= reach; dz++) {
				if (dx * dx + dz * dz > reach * reach) {
					continue;
				}
				if (!level.getBlockState(pos.setWithOffset(origin, dx, SLOPE, dz)).isAir()) {
					return false;
				}
				for (int y = -SLOPE - 1; y >= -depth - 2; y--) {
					if (!level.getBlockState(pos.setWithOffset(origin, dx, y, dz)).isSolidRender()) {
						return false;
					}
				}
			}
		}
		return true;
	}
}
