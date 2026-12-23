package com.norako.fracturia.dimension.sift.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.norako.fracturia.registry.FracturiaBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.IntProviders;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * Des blocs de roche carrés, serrés les uns contre les autres. foliage : la chance que le plus haut soit coiffé de Vermeille.
 */
public record SiftOutcropFeature(Block rock, IntProvider width, IntProvider height, IntProvider parts, float foliage) implements Feature {
	public static final MapCodec<SiftOutcropFeature> CODEC = RecordCodecBuilder.mapCodec(
		i -> i.group(
				BuiltInRegistries.BLOCK.byNameCodec().fieldOf("rock").forGetter(SiftOutcropFeature::rock),
				IntProviders.codec(1, 7).fieldOf("width").forGetter(SiftOutcropFeature::width),
				IntProviders.codec(1, 24).fieldOf("height").forGetter(SiftOutcropFeature::height),
				IntProviders.codec(1, 8).fieldOf("parts").forGetter(SiftOutcropFeature::parts),
				Codec.floatRange(0.0F, 1.0F).fieldOf("foliage").forGetter(SiftOutcropFeature::foliage)
			)
			.apply(i, SiftOutcropFeature::new)
	);
	private static final int MAX_SLOPE = 5;

	@Override
	public MapCodec<SiftOutcropFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
		if (!SiftRock.isSteady(level, origin, 4.0F, MAX_SLOPE) || !level.getFluidState(origin.below()).isEmpty()) {
			return false;
		}
		int tallest = this.height.sample(random);
		int count = this.parts.sample(random);
		int x = origin.getX();
		int z = origin.getZ();
		for (int part = 0; part < count; part++) {
			int wide = this.width.sample(random);
			int deep = this.width.sample(random);
			int tall = part == 0 ? tallest : Math.max(1, Math.round(tallest * (0.25F + 0.6F * random.nextFloat())));
			int top = SiftRock.ground(level, x, z) + tall - 1;
			for (int dx = 0; dx < wide; dx++) {
				for (int dz = 0; dz < deep; dz++) {
					int bottom = SiftRock.ground(level, x + dx, z + dz) - 1;
					for (int y = bottom; y <= top; y++) {
						level.setBlock(new BlockPos(x + dx, y, z + dz), this.rock.defaultBlockState(), 2);
					}
				}
			}
			if (part == 0 && random.nextFloat() < this.foliage) {
				crown(level, random, new BlockPos(x, top + 1, z), wide, deep);
			}
			x = origin.getX() + random.nextIntBetweenInclusive(-wide, wide);
			z = origin.getZ() + random.nextIntBetweenInclusive(-deep, deep);
		}
		return true;
	}

	/** Un feuillage bas qui déborde du sommet et retombe un peu sur les côtés. */
	static void crown(WorldGenLevel level, RandomSource random, BlockPos corner, int wide, int deep) {
		BlockState leaves = FracturiaBlocks.VERMEIL_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
		for (int dx = -1; dx <= wide; dx++) {
			for (int dz = -1; dz <= deep; dz++) {
				boolean side = dx < 0 || dz < 0 || dx == wide || dz == deep;
				boolean angle = (dx < 0 || dx == wide) && (dz < 0 || dz == deep);
				if (angle || random.nextInt(side ? 2 : 8) == 0) {
					continue;
				}
				int drop = side ? 1 + random.nextInt(2) : 0;
				for (int y = 0; y >= -drop; y--) {
					BlockPos pos = corner.offset(dx, y, dz);
					if (level.getBlockState(pos).isAir()) {
						level.setBlock(pos, leaves, 2);
					}
				}
			}
		}
	}
}
