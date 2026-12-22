package com.norako.fracturia.dimension.sift.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.IntProviders;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * Rocher suspendu au-dessus d'un gouffre : plat dessus, en pointe dessous.
 */
public record SiftFloatingRockFeature(IntProvider altitude, IntProvider radius, int maxGround) implements Feature {
	public static final MapCodec<SiftFloatingRockFeature> CODEC = RecordCodecBuilder.mapCodec(
		i -> i.group(
				IntProviders.codec(0, 255).fieldOf("altitude").forGetter(SiftFloatingRockFeature::altitude),
				IntProviders.codec(2, 9).fieldOf("radius").forGetter(SiftFloatingRockFeature::radius),
				Codec.INT.fieldOf("max_ground").forGetter(SiftFloatingRockFeature::maxGround)
			)
			.apply(i, SiftFloatingRockFeature::new)
	);

	@Override
	public MapCodec<SiftFloatingRockFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
		if (SiftRock.ground(level, origin.getX(), origin.getZ()) > maxGround) {
			return false;
		}
		int radius = this.radius.sample(random);
		int top = altitude.sample(random);
		float[][] facets = SiftRock.facets(random, 1.0F);
		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= radius; dz++) {
				float facet = SiftRock.facet(facets, dx, dz);
				float edge = 1.0F - (Mth.sqrt(dx * dx + dz * dz) + facet * 1.5F) / radius;
				if (edge <= 0.0F) {
					continue;
				}
				int x = origin.getX() + dx;
				int z = origin.getZ() + dz;
				int columnTop = top - Math.round(facet);
				int bottom = columnTop - Math.round(edge * radius * (1.0F + facet * 0.8F)) - 1;
				if (SiftRock.ground(level, x, z) < bottom) {
					SiftRock.fill(level, x, z, bottom, columnTop);
				}
			}
		}
		return true;
	}
}
