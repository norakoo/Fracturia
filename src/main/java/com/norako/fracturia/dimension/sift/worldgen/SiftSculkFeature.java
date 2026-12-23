package com.norako.fracturia.dimension.sift.worldgen;

import com.mojang.serialization.MapCodec;
import com.norako.fracturia.registry.FracturiaDimensions;
import com.norako.fracturia.registry.FracturiaTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/** Le Sculk qui ronge les parois du Sift : absent près de la surface, il gagne du terrain à mesure qu'on descend. */
public record SiftSculkFeature() implements Feature {
	public static final MapCodec<SiftSculkFeature> CODEC = MapCodec.unit(new SiftSculkFeature());
	private static final int CHUNK = 16;
	private static final int BOTTOM = -60;
	/** Au-dessus de cette hauteur, aucun Sculk. */
	private static final int TOP = 24;
	/** Lullaby Cave résiste : le Sculk n'y touche que les salles les plus basses. */
	private static final int LULLABY_TOP = -30;
	/** Seuils du bruit tout en haut et tout au fond. Plus le seuil est bas, plus il y a de Sculk. */
	private static final float RARE = 0.95F;
	private static final float COMMON = -0.25F;
	/** Largeur de la bordure de veines autour des plaques. */
	private static final float VEINS = 0.16F;
	private static final float SENSOR_CHANCE = 0.006F;
	private static final SimplexNoise SHAPE = new SimplexNoise(RandomSource.create(3001L));

	@Override
	public MapCodec<SiftSculkFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
		int startX = origin.getX() & -CHUNK;
		int startZ = origin.getZ() & -CHUNK;
		boolean placed = false;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		BlockPos.MutableBlockPos wall = new BlockPos.MutableBlockPos();
		for (int x = startX; x < startX + CHUNK; x++) {
			for (int z = startZ; z < startZ + CHUNK; z++) {
				for (int y = BOTTOM; y < TOP; y++) {
					if (!level.getBlockState(pos.set(x, y, z)).isAir()) {
						continue;
					}
					BlockState veins = Blocks.SCULK_VEIN.defaultBlockState();
					boolean veined = false;
					for (Direction side : Direction.values()) {
						BlockState rock = level.getBlockState(wall.setWithOffset(pos, side));
						if (!rock.is(FracturiaTags.SCULK_SPREADS_ON)) {
							continue;
						}
						float strength = strength(level, wall);
						if (strength > 0.0F) {
							level.setBlock(wall, Blocks.SCULK.defaultBlockState(), 2);
							placed = true;
							if (side == Direction.DOWN && random.nextFloat() < SENSOR_CHANCE) {
								level.setBlock(pos, Blocks.SCULK_SENSOR.defaultBlockState(), 2);
								veined = false;
								break;
							}
						} else if (strength > -VEINS && random.nextFloat() < 0.7F) {
							veins = veins.setValue(MultifaceBlock.getFaceProperty(side), true);
							veined = true;
						}
					}
					if (veined && level.getBlockState(pos).isAir()) {
						level.setBlock(pos, veins, 2);
					}
				}
			}
		}
		return placed;
	}

	/** Positif : du Sculk. Un peu négatif : des veines. */
	private static float strength(WorldGenLevel level, BlockPos pos) {
		int top = level.getBiome(pos).is(FracturiaDimensions.LULLABY_CAVE) ? LULLABY_TOP : TOP;
		if (pos.getY() >= top) {
			return -1.0F;
		}
		float threshold = Mth.lerp((float) (top - pos.getY()) / (top - BOTTOM), RARE, COMMON);
		double large = SHAPE.get(pos.getX() / 26.0, pos.getY() / 20.0, pos.getZ() / 26.0);
		double small = SHAPE.get(pos.getX() / 7.0, pos.getY() / 7.0 + 100.0, pos.getZ() / 7.0);
		return (float) (large * 0.8 + small * 0.35) - threshold;
	}
}
