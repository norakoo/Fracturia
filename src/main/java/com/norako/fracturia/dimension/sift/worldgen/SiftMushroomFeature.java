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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * Une Sporelle : un pied carré en Mycélite, un large bord doré et un chapeau en deux ou trois étages.
 */
public record SiftMushroomFeature(IntProvider height, IntProvider radius) implements Feature {
	public static final MapCodec<SiftMushroomFeature> CODEC = RecordCodecBuilder.mapCodec(
		i -> i.group(
				IntProviders.codec(2, 40).fieldOf("height").forGetter(SiftMushroomFeature::height),
				IntProviders.codec(1, 10).fieldOf("radius").forGetter(SiftMushroomFeature::radius)
			)
			.apply(i, SiftMushroomFeature::new)
	);

	@Override
	public MapCodec<SiftMushroomFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
		int radius = this.radius.sample(random);
		int height = this.height.sample(random);
		int ground = SiftRock.floor(level, origin.getX(), origin.getY(), origin.getZ());
		int cap = ground + height;
		if (!level.getFluidState(origin.below()).isEmpty() || !isFree(level, origin, radius, cap)) {
			return false;
		}
		int stem = radius < 3 ? 1 : radius < 6 ? 2 : 3;
		for (int dx = -stem / 2; dx < stem - stem / 2; dx++) {
			for (int dz = -stem / 2; dz < stem - stem / 2; dz++) {
				for (int y = SiftRock.floor(level, origin.getX() + dx, origin.getY(), origin.getZ() + dz) - 1; y < cap; y++) {
					level.setBlock(new BlockPos(origin.getX() + dx, y, origin.getZ() + dz), FracturiaBlocks.MYCELITE.defaultBlockState(), 2);
				}
			}
		}
		boolean large = radius >= 5;
		// Le bord retombe d'un bloc sur les grandes Sporelles.
		if (large) {
			disc(level, origin.atY(cap - 1), radius, radius - 1.4F, FracturiaBlocks.SPORECAP_RIM);
		}
		disc(level, origin.atY(cap), radius, -1.0F, FracturiaBlocks.SPORECAP_RIM);
		int tier = cap + 1;
		for (float r = radius * (large ? 0.72F : 0.6F); r >= 0.9F && tier < cap + 4; r *= 0.68F) {
			disc(level, origin.atY(tier++), r, -1.0F, FracturiaBlocks.SPORECAP);
		}
		return true;
	}

	/** Les chapeaux peuvent se superposer, mais pas se traverser. */
	private static boolean isFree(WorldGenLevel level, BlockPos origin, int radius, int cap) {
		for (int dx = -radius; dx <= radius; dx += Math.max(1, radius / 2)) {
			for (int dz = -radius; dz <= radius; dz += Math.max(1, radius / 2)) {
				for (int y = -1; y <= 3; y++) {
					if (!level.getBlockState(new BlockPos(origin.getX() + dx, cap + y, origin.getZ() + dz)).isAir()) {
						return false;
					}
				}
			}
		}
		return true;
	}

	/** Un disque aux coins coupés, creux jusqu'à inner. */
	private static void disc(WorldGenLevel level, BlockPos center, float radius, float inner, Block block) {
		int reach = Mth.ceil(radius);
		for (int dx = -reach; dx <= reach; dx++) {
			for (int dz = -reach; dz <= reach; dz++) {
				float distance = Mth.sqrt(dx * dx + dz * dz);
				BlockPos pos = center.offset(dx, 0, dz);
				if (distance <= radius + 0.4F && distance > inner && level.getBlockState(pos).isAir()) {
					level.setBlock(pos, block.defaultBlockState(), 2);
				}
			}
		}
	}
}
