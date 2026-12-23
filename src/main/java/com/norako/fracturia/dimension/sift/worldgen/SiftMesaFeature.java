package com.norako.fracturia.dimension.sift.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.norako.fracturia.registry.FracturiaBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.IntProviders;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * Rocher à sommet sombre. Large, c'est une table au bord relevé, creuse au milieu ; mince, c'est un amas d'aiguilles.
 */
public record SiftMesaFeature(IntProvider radius, IntProvider height, boolean crater) implements Feature {
	public static final MapCodec<SiftMesaFeature> CODEC = RecordCodecBuilder.mapCodec(
		i -> i.group(
				IntProviders.codec(1, 11).fieldOf("radius").forGetter(SiftMesaFeature::radius),
				IntProviders.codec(1, 40).fieldOf("height").forGetter(SiftMesaFeature::height),
				Codec.BOOL.fieldOf("crater").forGetter(SiftMesaFeature::crater)
			)
			.apply(i, SiftMesaFeature::new)
	);
	private static final int MAX_SLOPE = 6;
	private static final int CAP_HEIGHT = 2;
	private static final float RIM = 1.7F;

	@Override
	public MapCodec<SiftMesaFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
		int radius = this.radius.sample(random);
		int height = this.height.sample(random);
		int ground = SiftRock.ground(level, origin.getX(), origin.getZ());
		if (!SiftRock.isSteady(level, origin, radius, MAX_SLOPE)) {
			return false;
		}
		float[][] facets = SiftRock.facets(random, 1.0F);
		float wave = random.nextFloat() * Mth.TWO_PI;
		int reach = Math.min(SiftRock.MAX_REACH, radius + 3);
		for (int dx = -reach; dx <= reach; dx++) {
			for (int dz = -reach; dz <= reach; dz++) {
				float edge = radius * (1.0F + 0.12F * Mth.sin(2.0F * (float) Mth.atan2(dz, dx) + wave));
				float distance = Mth.sqrt(dx * dx + dz * dz) - edge;
				float facet = SiftRock.facet(facets, dx, dz);
				int x = origin.getX() + dx;
				int z = origin.getZ() + dz;
				int bottom = Math.max(SiftRock.ground(level, x, z), ground - MAX_SLOPE);
				if (this.crater) {
					int top = ground + height;
					if (distance <= -facet) {
						column(level, x, z, bottom, distance < -RIM ? top - 1 : top, distance >= -RIM);
					} else if (distance <= 1.0F) {
						column(level, x, z, Math.max(bottom, top - CAP_HEIGHT + 1), top, true);
					}
				} else if (distance <= 0.6F) {
					int top = ground + Math.round(height * (1.0F - (distance + edge) / (edge + 1.0F)) * (0.55F + 0.75F * random.nextFloat()));
					column(level, x, z, bottom, top, true);
				}
			}
		}
		return true;
	}

	private static void column(WorldGenLevel level, int x, int z, int bottom, int top, boolean dark) {
		if (top < bottom) {
			return;
		}
		SiftRock.fill(level, x, z, bottom, top);
		BlockState cap = (dark ? FracturiaBlocks.DUSK_ECHORITE : FracturiaBlocks.ECHORITE).defaultBlockState();
		level.setBlock(new BlockPos(x, top, z), cap, 2);
	}
}
