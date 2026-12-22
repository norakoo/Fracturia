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
 * Arche naturelle : deux jambes épaisses reliées par un pont de roche.
 */
public record SiftArchFeature(IntProvider height, IntProvider halfSpan, IntProvider halfWidth) implements Feature {
	public static final MapCodec<SiftArchFeature> CODEC = RecordCodecBuilder.mapCodec(
		i -> i.group(
				IntProviders.codec(10, 60).fieldOf("height").forGetter(SiftArchFeature::height),
				IntProviders.codec(7, 13).fieldOf("half_span").forGetter(SiftArchFeature::halfSpan),
				IntProviders.codec(1, 5).fieldOf("half_width").forGetter(SiftArchFeature::halfWidth)
			)
			.apply(i, SiftArchFeature::new)
	);
	private static final int MAX_SLOPE = 10;
	private static final float LEG_THICKNESS = 3.5F;
	private static final int BRIDGE_THICKNESS = 4;

	@Override
	public MapCodec<SiftArchFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
		int halfSpan = this.halfSpan.sample(random);
		int halfWidth = this.halfWidth.sample(random);
		float angle = random.nextFloat() * Mth.PI;
		float cos = Mth.cos(angle);
		float sin = Mth.sin(angle);
		int legX = Math.round(cos * (halfSpan - 2));
		int legZ = Math.round(sin * (halfSpan - 2));
		BlockPos firstLeg = origin.offset(legX, 0, legZ);
		BlockPos secondLeg = origin.offset(-legX, 0, -legZ);
		int ground = SiftRock.ground(level, origin.getX(), origin.getZ());
		int first = SiftRock.ground(level, firstLeg.getX(), firstLeg.getZ());
		int second = SiftRock.ground(level, secondLeg.getX(), secondLeg.getZ());
		if (Math.max(first, second) - ground > MAX_SLOPE || Math.abs(first - second) > MAX_SLOPE
			|| !SiftRock.isSteady(level, firstLeg, halfWidth + 1, MAX_SLOPE) || !SiftRock.isSteady(level, secondLeg, halfWidth + 1, MAX_SLOPE)) {
			return false;
		}

		int top = Math.max(first, second) + this.height.sample(random);
		int floor = Math.min(first, second);
		float opening = halfSpan - LEG_THICKNESS;
		float openingHeight = top - BRIDGE_THICKNESS - floor;
		float[][] facets = SiftRock.facets(random, 1.0F);
		for (int dx = -SiftRock.MAX_REACH; dx <= SiftRock.MAX_REACH; dx++) {
			for (int dz = -SiftRock.MAX_REACH; dz <= SiftRock.MAX_REACH; dz++) {
				float facet = SiftRock.facet(facets, dx, dz);
				float along = Math.abs(dx * cos + dz * sin);
				float across = Math.abs(dz * cos - dx * sin) + facet * 1.4F;
				int x = origin.getX() + dx;
				int z = origin.getZ() + dz;
				int bottom = SiftRock.ground(level, x, z);
				if (floor - bottom > MAX_SLOPE) {
					bottom = floor;
				}
				int columnTop = top - Math.round(facet * 2.0F) - Math.round(Mth.square(along / halfSpan) * 3.0F);
				int start = Integer.MIN_VALUE;
				for (int y = bottom; y <= columnTop + 1; y++) {
					float flare = 2.5F * Mth.clamp(1.0F - (y - floor) / (openingHeight * 0.5F), 0.0F, 1.0F);
					float hole = Mth.square(Mth.square((along + facet * 0.8F) / opening)) + Mth.square(Mth.square((y - floor) / openingHeight));
					boolean solid = y <= columnTop && across <= halfWidth + 1 + flare && along + facet <= halfSpan + flare * 0.6F && hole > 1.0F;
					if (solid && start == Integer.MIN_VALUE) {
						start = y;
					} else if (!solid && start != Integer.MIN_VALUE) {
						SiftRock.fill(level, x, z, start, y - 1);
						start = Integer.MIN_VALUE;
					}
				}
			}
		}
		return true;
	}
}
