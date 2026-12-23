package com.norako.fracturia.dimension.sift.worldgen;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.norako.fracturia.registry.FracturiaBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.IntProviders;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/** Une flaque d'ichor d'un bloc de profondeur, entourée de mousse. Chaque bloc doit être retenu par le sol. */
public record SiftHallPoolFeature(IntProvider radius) implements Feature {
	public static final MapCodec<SiftHallPoolFeature> CODEC = RecordCodecBuilder.mapCodec(
		i -> i.group(IntProviders.codec(1, 8).fieldOf("radius").forGetter(SiftHallPoolFeature::radius)).apply(i, SiftHallPoolFeature::new)
	);

	@Override
	public MapCodec<SiftHallPoolFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
		int radius = this.radius.sample(random);
		float wave = random.nextFloat() * Mth.TWO_PI;
		boolean placed = false;
		for (int dx = -radius - 2; dx <= radius + 2; dx++) {
			for (int dz = -radius - 2; dz <= radius + 2; dz++) {
				float edge = radius * (0.85F + 0.25F * Mth.sin(2.0F * (float) Mth.atan2(dz, dx) + wave));
				float distance = Mth.sqrt(dx * dx + dz * dz) - edge;
				BlockPos floor = origin.offset(dx, -1, dz);
				if (distance > 1.8F || !level.getBlockState(floor).isSolidRender() || !level.getBlockState(floor.above()).isAir()) {
					continue;
				}
				if (distance > 0.0F || !isHeld(level, floor)) {
					level.setBlock(floor, FracturiaBlocks.DREAMMOSS.defaultBlockState(), 2);
				} else {
					level.setBlock(floor, FracturiaBlocks.ICHOR.defaultBlockState(), 2);
					placed = true;
				}
			}
		}
		return placed;
	}

	private static boolean isHeld(WorldGenLevel level, BlockPos pos) {
		for (Direction side : Direction.values()) {
			if (side != Direction.UP && !level.getBlockState(pos.relative(side)).isSolidRender() && !level.getBlockState(pos.relative(side)).is(FracturiaBlocks.ICHOR)) {
				return false;
			}
		}
		return true;
	}
}
