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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * Une cuvette ronde en gradins, au fond de gravier.
 */
public record SiftCraterFeature(IntProvider radius) implements Feature {
	public static final MapCodec<SiftCraterFeature> CODEC = RecordCodecBuilder.mapCodec(
		i -> i.group(IntProviders.codec(4, 13).fieldOf("radius").forGetter(SiftCraterFeature::radius)).apply(i, SiftCraterFeature::new)
	);
	private static final int MAX_SLOPE = 4;
	private static final int DEPTH = 4;
	private static final float RIM = 1.6F;

	@Override
	public MapCodec<SiftCraterFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
		int radius = this.radius.sample(random);
		int ground = SiftRock.ground(level, origin.getX(), origin.getZ());
		if (!SiftRock.isSteady(level, origin, radius, MAX_SLOPE) || hasIchor(level, origin, radius)) {
			return false;
		}
		float wave = random.nextFloat() * Mth.TWO_PI;
		int reach = Math.min(radius + 3, SiftRock.MAX_REACH);
		for (int dx = -reach; dx <= reach; dx++) {
			for (int dz = -reach; dz <= reach; dz++) {
				float edge = radius * (1.0F + 0.07F * Mth.sin(3.0F * (float) Mth.atan2(dz, dx) + wave)) + random.nextFloat() * 0.6F;
				float distance = Mth.sqrt(dx * dx + dz * dz) - edge;
				if (distance > RIM) {
					continue;
				}
				int x = origin.getX() + dx;
				int z = origin.getZ() + dz;
				int floor = distance > 0.0F ? ground : ground - 1 - Math.min(DEPTH, (int) (-distance / 1.4F));
				boolean bottom = floor < ground - DEPTH;
				Block soil = bottom ? FracturiaBlocks.MUTED_GRAVEL : FracturiaBlocks.PALESILT;
				for (int y = Math.max(ground + 2, SiftRock.ground(level, x, z)); y > floor; y--) {
					if (level.getFluidState(new BlockPos(x, y, z)).isEmpty()) {
						level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 2);
					}
				}
				for (int n = 0; n < 3; n++) {
					level.setBlock(new BlockPos(x, floor - n, z), soil.defaultBlockState(), 2);
				}
			}
		}
		return true;
	}

	/** Un cratère ne perce pas le bord d'un bassin. */
	private static boolean hasIchor(WorldGenLevel level, BlockPos origin, int radius) {
		int reach = Math.min(radius + 4, SiftRock.MAX_REACH);
		for (int dx = -reach; dx <= reach; dx += 2) {
			for (int dz = -reach; dz <= reach; dz += 2) {
				int x = origin.getX() + dx;
				int z = origin.getZ() + dz;
				int ground = SiftRock.ground(level, x, z);
				// La surface d'un bassin peut être plus basse que le sol d'origine.
				for (int y = ground - 1; y >= ground - 1 - SiftBasinFeature.MAX_SLOPE; y--) {
					if (!level.getFluidState(new BlockPos(x, y, z)).isEmpty()) {
						return true;
					}
				}
			}
		}
		return false;
	}
}
