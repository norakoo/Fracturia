package com.norako.fracturia.dimension.sift.worldgen;

import com.mojang.serialization.MapCodec;
import com.norako.fracturia.dimension.sift.structure.OutsideBurrowFilter;
import com.norako.fracturia.registry.FracturiaBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * Le sol déborde des falaises de tout un chunk, et pend en dents de longueurs inégales.
 */
public record SiftLipsFeature() implements Feature {
	public static final MapCodec<SiftLipsFeature> CODEC = MapCodec.unit(SiftLipsFeature::new);
	private static final int CHUNK = 16;
	/** Hauteur de vide à partir de laquelle un bord est une falaise. */
	private static final int CLIFF = 6;
	private static final int LOWEST = 45;
	private static final int WIDTH = 4;
	/** Épaisseur de terre laissée sous la surface. */
	private static final int UNDER_SOIL = 8;
	private static final int LONGEST = 5;

	@Override
	public MapCodec<SiftLipsFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
		int startX = origin.getX() & -CHUNK;
		int startZ = origin.getZ() & -CHUNK;
		boolean placed = false;
		for (int x = startX; x < startX + CHUNK; x++) {
			for (int z = startZ; z < startZ + CHUNK; z++) {
				int ground = SiftRock.ground(level, x, z);
				bareLedges(level, x, z, ground);
				BlockPos edge = new BlockPos(x, ground - 1, z);
				BlockState soil = level.getBlockState(edge);
				if (ground < LOWEST || !isSoil(soil)) {
					continue;
				}
				for (Direction side : Direction.Plane.HORIZONTAL) {
					BlockPos over = edge.relative(side);
					if (ground - SiftRock.ground(level, over.getX(), over.getZ()) >= CLIFF && isWide(level, edge, side.getOpposite(), ground)
						&& OutsideBurrowFilter.isOutside(level, over)) {
						hang(level, random, over, soil, side);
						placed = true;
					}
				}
			}
		}
		return placed;
	}

	/** Remet la roche à nu sur les rebords d'un seul bloc, au milieu des parois. */
	private static void bareLedges(WorldGenLevel level, int x, int z, int ground) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, 0, z);
		for (int y = ground - UNDER_SOIL; y >= LOWEST; y--) {
			BlockState state = level.getBlockState(pos.setY(y));
			if (isSoil(state) && !state.is(FracturiaBlocks.DREAMMOSS)) {
				level.setBlock(pos, FracturiaBlocks.ECHORITE.defaultBlockState(), 2);
			}
		}
		if (isSoil(level.getBlockState(pos.setY(ground - 1))) && !level.getBlockState(pos).is(FracturiaBlocks.DREAMMOSS)) {
			for (Direction side : Direction.Plane.HORIZONTAL) {
				boolean wall = SiftRock.ground(level, x + side.getStepX(), z + side.getStepZ()) - ground >= CLIFF;
				boolean drop = ground - SiftRock.ground(level, x - side.getStepX(), z - side.getStepZ()) >= CLIFF;
				if (wall && drop) {
					level.setBlock(pos, FracturiaBlocks.ECHORITE.defaultBlockState(), 2);
					return;
				}
			}
		}
	}

	/** Faux sur une corniche étroite : le sol n'y déborde pas. */
	private static boolean isWide(WorldGenLevel level, BlockPos edge, Direction inland, int ground) {
		BlockPos back = edge.relative(inland, WIDTH);
		return Math.abs(SiftRock.ground(level, back.getX(), back.getZ()) - ground) <= CLIFF / 2;
	}

	private static void hang(WorldGenLevel level, RandomSource random, BlockPos top, BlockState soil, Direction side) {
		// Une longueur par paire de colonnes, pour des dents larges.
		int tooth = Math.floorMod((top.getX() >> 1) * 7 + (top.getZ() >> 1) * 13, LONGEST);
		column(level, top, soil, 1 + tooth + random.nextInt(2));
		if (tooth > 1 && random.nextInt(3) > 0) {
			column(level, top.relative(side), soil, 1 + random.nextInt(tooth));
		}
	}

	private static void column(WorldGenLevel level, BlockPos top, BlockState soil, int length) {
		boolean mossy = soil.is(FracturiaBlocks.DREAMMOSS) || soil.is(FracturiaBlocks.DUSK_ECHORITE);
		for (int n = 0; n < length && level.getBlockState(top.below(n)).isAir(); n++) {
			level.setBlock(top.below(n), mossy && n > 0 ? FracturiaBlocks.ECHORITE.defaultBlockState() : soil, 2);
		}
	}

	private static boolean isSoil(BlockState state) {
		return state.is(FracturiaBlocks.EMBERSOIL) || state.is(FracturiaBlocks.PALESILT) || state.is(FracturiaBlocks.DREAMMOSS)
			|| state.is(FracturiaBlocks.DUSK_ECHORITE);
	}
}
