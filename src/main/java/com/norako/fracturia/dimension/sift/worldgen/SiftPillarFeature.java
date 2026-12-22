package com.norako.fracturia.dimension.sift.worldgen;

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
 * Pilier géant : une base large, un fût creusé de cannelures et un chapeau qui déborde.
 * De plus petits piliers sont parfois collés à lui.
 */
public record SiftPillarFeature(IntProvider height, IntProvider radius, IntProvider companions) implements Feature {
	public static final MapCodec<SiftPillarFeature> CODEC = RecordCodecBuilder.mapCodec(
		i -> i.group(
				IntProviders.codec(8, 90).fieldOf("height").forGetter(SiftPillarFeature::height),
				IntProviders.codec(2, 9).fieldOf("radius").forGetter(SiftPillarFeature::radius),
				IntProviders.codec(0, 4).fieldOf("companions").forGetter(SiftPillarFeature::companions)
			)
			.apply(i, SiftPillarFeature::new)
	);
	/** Au-delà, le sol est trop penché ou creux pour porter un pilier. */
	private static final int MAX_SLOPE = 14;
	private static final int CAP_HEIGHT = 6;

	@Override
	public MapCodec<SiftPillarFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
		int radius = this.radius.sample(random);
		int ground = SiftRock.ground(level, origin.getX(), origin.getZ());
		if (!SiftRock.isSteady(level, origin, radius * 1.3F, MAX_SLOPE)) {
			return false;
		}

		int height = this.height.sample(random);
		float[][] facets = SiftRock.facets(random, 1.0F);
		int companions = this.companions.sample(random);
		for (int n = 0; n < companions; n++) {
			float angle = random.nextFloat() * Mth.TWO_PI;
			int small = Math.max(2, Math.round(radius * Mth.nextFloat(random, 0.35F, 0.55F)));
			float distance = radius + small * 0.6F;
			raise(level, origin, Mth.cos(angle) * distance, Mth.sin(angle) * distance, small, ground + Math.round(height * Mth.nextFloat(random, 0.25F, 0.65F)), ground, facets);
		}
		raise(level, origin, 0.0F, 0.0F, radius, ground + height, ground, facets);
		return true;
	}

	private static void raise(WorldGenLevel level, BlockPos origin, float centerX, float centerZ, int radius, int top, int ground, float[][] facets) {
		for (int dx = -SiftRock.MAX_REACH; dx <= SiftRock.MAX_REACH; dx++) {
			for (int dz = -SiftRock.MAX_REACH; dz <= SiftRock.MAX_REACH; dz++) {
				float facet = SiftRock.facet(facets, dx, dz);
				float distance = Mth.sqrt(Mth.square(dx - centerX) + Mth.square(dz - centerZ)) + facet * (1.0F + radius * 0.22F);
				if (distance > radius * 1.7F) {
					continue;
				}
				int x = origin.getX() + dx;
				int z = origin.getZ() + dz;
				int columnTop = top - Math.round(facet * 2.0F);
				int bottom = SiftRock.ground(level, x, z);
				if (ground - bottom > MAX_SLOPE) {
					bottom = ground;
				}
				int start = Integer.MIN_VALUE;
				for (int y = bottom; y <= columnTop + 1; y++) {
					boolean solid = y <= columnTop && distance <= radius * profile(y - ground, columnTop - y, top - ground);
					if (solid && start == Integer.MIN_VALUE) {
						start = y;
					} else if (!solid && start != Integer.MIN_VALUE) {
						SiftRock.fill(level, x, z, start, y - 1);
						start = Integer.MIN_VALUE;
					}
				}
			}
		}
	}

	/** Largeur du pilier, en part de son rayon, selon la distance au sol et au sommet. */
	private static float profile(int fromGround, int fromTop, int height) {
		float base = 0.65F * Mth.clamp(1.0F - fromGround / (height * 0.3F), 0.0F, 1.0F);
		float cap = fromTop < CAP_HEIGHT ? 0.5F - 0.09F * fromTop : 0.0F;
		return 0.95F + base * base * 1.5F + cap;
	}
}
