package com.norako.fracturia.dimension.sift.worldgen;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.norako.fracturia.registry.FracturiaBlocks;
import com.norako.fracturia.registry.FracturiaTags;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.IntProviders;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * Bassin d'ichor creusé dans un sol à peu près plat : bords irréguliers, plus profond au milieu, parfois un îlot.
 */
public record SiftBasinFeature(IntProvider radius, IntProvider depth, Block rock, Optional<Block> shore) implements Feature {
	public static final MapCodec<SiftBasinFeature> CODEC = RecordCodecBuilder.mapCodec(
		i -> i.group(
				IntProviders.codec(2, 11).fieldOf("radius").forGetter(SiftBasinFeature::radius),
				IntProviders.codec(1, 6).fieldOf("depth").forGetter(SiftBasinFeature::depth),
				BuiltInRegistries.BLOCK.byNameCodec().optionalFieldOf("rock", FracturiaBlocks.ECHORITE).forGetter(SiftBasinFeature::rock),
				BuiltInRegistries.BLOCK.byNameCodec().optionalFieldOf("shore").forGetter(SiftBasinFeature::shore)
			)
			.apply(i, SiftBasinFeature::new)
	);
	private static final int MAX_SLOPE = 6;
	/** Pas de bassin au fond des gouffres. */
	private static final int LOWEST_GROUND = 40;
	private static final float RIM = 1.6F;
	/** Largeur de la berge. */
	private static final float SHORE = 4.5F;
	private static final int ISLAND_MIN_RADIUS = 7;
	private static final float ISLAND_CHANCE = 0.5F;

	@Override
	public MapCodec<SiftBasinFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
		int radius = this.radius.sample(random);
		int depth = this.depth.sample(random);
		float firstWave = random.nextFloat() * Mth.TWO_PI;
		float secondWave = random.nextFloat() * Mth.TWO_PI;
		int size = SiftRock.MAX_REACH * 2 + 1;
		// Distance au bord de chaque colonne : négative dans le bassin, de 0 à RIM sur la berge.
		float[][] shore = new float[size][size];
		int lowest = Integer.MAX_VALUE;
		int highest = Integer.MIN_VALUE;
		for (int dx = -SiftRock.MAX_REACH; dx <= SiftRock.MAX_REACH; dx++) {
			for (int dz = -SiftRock.MAX_REACH; dz <= SiftRock.MAX_REACH; dz++) {
				float angle = (float) Mth.atan2(dz, dx);
				float edge = radius * (1.0F + 0.14F * Mth.sin(2.0F * angle + firstWave) + 0.08F * Mth.sin(3.0F * angle + secondWave));
				float distance = Mth.sqrt(dx * dx + dz * dz) - edge;
				shore[dx + SiftRock.MAX_REACH][dz + SiftRock.MAX_REACH] = distance;
				if (distance <= RIM) {
					int x = origin.getX() + dx;
					int z = origin.getZ() + dz;
					int ground = SiftRock.ground(level, x, z);
					BlockPos above = new BlockPos(x, ground, z);
					// Déjà pris par un rocher ou par un autre bassin.
					if (isRock(level.getBlockState(above)) || !level.getBlockState(above.below()).isSolidRender()) {
						return false;
					}
					lowest = Math.min(lowest, ground);
					highest = Math.max(highest, ground);
				}
			}
		}
		if (lowest < LOWEST_GROUND || highest - lowest > MAX_SLOPE) {
			return false;
		}

		boolean island = radius >= ISLAND_MIN_RADIUS && random.nextFloat() < ISLAND_CHANCE;
		int islandX = random.nextIntBetweenInclusive(-radius / 3, radius / 3);
		int islandZ = random.nextIntBetweenInclusive(-radius / 3, radius / 3);
		float islandRadius = 1.2F + random.nextFloat() * 1.4F;
		for (int dx = -SiftRock.MAX_REACH; dx <= SiftRock.MAX_REACH; dx++) {
			for (int dz = -SiftRock.MAX_REACH; dz <= SiftRock.MAX_REACH; dz++) {
				float distance = shore[dx + SiftRock.MAX_REACH][dz + SiftRock.MAX_REACH];
				int x = origin.getX() + dx;
				int z = origin.getZ() + dz;
				if (distance > 0.0F && distance < SHORE - 1.5F * random.nextFloat()) {
					whiten(level, x, z, lowest);
				}
				if (distance > RIM) {
					continue;
				}
				if (distance > 0.0F) {
					seal(level, x, z, lowest - depth - 1, lowest - 1);
				} else if (island && Mth.square(dx - islandX) + Mth.square(dz - islandZ) <= Mth.square(islandRadius)) {
					raise(level, x, z, lowest - depth - 1, lowest);
				} else {
					int here = 1 + Math.round((depth - 1) * (1.0F - Mth.square(1.0F + distance / radius)));
					dig(level, x, z, lowest, Mth.clamp(here, 1, depth));
				}
			}
		}
		return true;
	}

	/** Vrai si un pilier, une arche ou un rocher est posé là. */
	private static boolean isRock(BlockState state) {
		return state.is(FracturiaTags.SIFT_GROUND);
	}

	/** Remplace le sol par la berge, si le biome en a une. */
	private void whiten(WorldGenLevel level, int x, int z, int lowest) {
		int ground = SiftRock.ground(level, x, z);
		if (this.shore.isPresent() && Math.abs(ground - lowest) <= 2) {
			level.setBlock(new BlockPos(x, ground - 1, z), this.shore.get().defaultBlockState(), 2);
		}
	}

	/** Creuse une colonne : air au-dessus de la surface, puis ichor, puis un fond de roche. */
	private void dig(WorldGenLevel level, int x, int z, int surface, int depth) {
		int ground = SiftRock.ground(level, x, z);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, ground, z);
		if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
			// Un arbre du chunk voisin est déjà là : il garde un socle sous lui.
			seal(level, x, z, surface - depth - 1, ground - 1);
			return;
		}
		for (int y = ground; y >= surface; y--) {
			level.setBlock(pos.setY(y), Blocks.AIR.defaultBlockState(), 2);
		}
		for (int y = surface - 1; y >= surface - depth; y--) {
			level.setBlock(pos.setY(y), FracturiaBlocks.ICHOR.defaultBlockState(), 2);
		}
		seal(level, x, z, surface - depth - 2, surface - depth - 1);
		if (level.getBlockState(pos.setY(surface - depth - 1)).is(FracturiaBlocks.DREAMMOSS)) {
			level.setBlock(pos, this.rock.defaultBlockState(), 2);
		}
	}

	/** Îlot : le sol dépasse d'un bloc. */
	private void raise(WorldGenLevel level, int x, int z, int bottom, int top) {
		seal(level, x, z, bottom, top);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, top, z);
		for (int y = SiftRock.ground(level, x, z) - 1; y > top; y--) {
			level.setBlock(pos.setY(y), Blocks.AIR.defaultBlockState(), 2);
		}
		level.setBlock(pos.setY(top), this.shore.orElse(FracturiaBlocks.DREAMMOSS).defaultBlockState(), 2);
		level.setBlock(pos.setY(top - 1), this.rock.defaultBlockState(), 2);
	}

	/** Bouche les trous d'une colonne, pour que l'ichor ne s'écoule pas. */
	private void seal(WorldGenLevel level, int x, int z, int bottom, int top) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, 0, z);
		for (int y = bottom; y <= top; y++) {
			BlockState state = level.getBlockState(pos.setY(y));
			if (!state.isSolidRender() && !state.is(FracturiaBlocks.ICHOR)) {
				level.setBlock(pos, this.rock.defaultBlockState(), 2);
			}
		}
	}
}
