package com.norako.fracturia.dimension.sift.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.norako.fracturia.registry.FracturiaBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * Le squelette d'un Fredonneur : deux rangées de côtes qui se penchent l'une vers l'autre, ou son crâne à moitié enterré.
 */
public record SiftBonesFeature(boolean skull) implements Feature {
	public static final MapCodec<SiftBonesFeature> CODEC = RecordCodecBuilder.mapCodec(
		i -> i.group(Codec.BOOL.fieldOf("skull").forGetter(SiftBonesFeature::skull)).apply(i, SiftBonesFeature::new)
	);
	private static final int MAX_SLOPE = 5;
	private static final int SPACING = 5;
	private static final int THICKNESS = 3;
	/** De combien chaque étage de la côte avance vers l'intérieur. */
	private static final int[] LEAN = {0, 0, 0, 1, 1, 2, 2, 3, 4};

	@Override
	public MapCodec<SiftBonesFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
		if (!SiftRock.isSteady(level, origin, 10.0F, MAX_SLOPE) || hasBones(level, origin)) {
			return false;
		}
		Direction along = Direction.Plane.HORIZONTAL.getRandomDirection(random);
		if (this.skull) {
			skull(level, random, origin, along);
		} else {
			ribs(level, random, origin, along);
		}
		return true;
	}

	/** Deux squelettes ne se mélangent pas. */
	private static boolean hasBones(WorldGenLevel level, BlockPos origin) {
		for (int dx = -12; dx <= 12; dx += 3) {
			for (int dz = -12; dz <= 12; dz += 3) {
				int x = origin.getX() + dx;
				int z = origin.getZ() + dz;
				if (level.getBlockState(new BlockPos(x, SiftRock.ground(level, x, z) - 1, z)).is(FracturiaBlocks.HUMBLER_BONE)) {
					return true;
				}
			}
		}
		return false;
	}

	private static void ribs(WorldGenLevel level, RandomSource random, BlockPos origin, Direction along) {
		int half = 6 + random.nextInt(2);
		for (int pair = -2; pair <= 2; pair++) {
			for (Direction side : new Direction[]{along.getClockWise(), along.getCounterClockWise()}) {
				// Quelques côtes sont cassées, les plus grandes sont au milieu.
				int height = LEAN.length - Math.abs(pair) + random.nextInt(2);
				if (random.nextInt(5) == 0) {
					height = 1 + random.nextInt(3);
				}
				BlockPos foot = origin.relative(along, pair * SPACING).relative(side, half);
				int ground = SiftRock.ground(level, foot.getX(), foot.getZ());
				for (int y = -2; y < Math.min(height, LEAN.length); y++) {
					int lean = y < 0 ? 0 : LEAN[y];
					// Au sommet, la côte s'allonge vers l'intérieur.
					int reach = y == LEAN.length - 1 ? 4 : y > 5 ? 3 : THICKNESS;
					for (int out = 0; out < reach; out++) {
						for (int wide = 0; wide < THICKNESS - (y > 6 ? 1 : 0); wide++) {
							bone(level, foot.relative(side, -lean - out).relative(along, wide).atY(ground + y));
						}
					}
				}
			}
		}
		// Des morceaux d'échine, couchés dans l'axe.
		for (int n = 0; n < 3; n++) {
			BlockPos piece = origin.relative(along, random.nextIntBetweenInclusive(-13, 13)).relative(along.getClockWise(), random.nextIntBetweenInclusive(-2, 2));
			int ground = SiftRock.ground(level, piece.getX(), piece.getZ());
			int length = 2 + random.nextInt(3);
			for (int a = 0; a < length; a++) {
				bone(level, piece.relative(along, a).atY(ground - 1));
				bone(level, piece.relative(along, a).atY(ground));
				bone(level, piece.relative(along, a).relative(along.getClockWise()).atY(ground));
			}
		}
	}

	/** Une boîte aux orbites carrées, coupée d'un sillon sur le dessus, enfoncée dans le sol. */
	private static void skull(WorldGenLevel level, RandomSource random, BlockPos origin, Direction face) {
		Direction right = face.getClockWise();
		int ground = SiftRock.ground(level, origin.getX(), origin.getZ());
		for (int a = -5; a <= 5; a++) {
			for (int d = -9; d <= 0; d++) {
				int top = 7 - (Math.abs(a) == 5 ? 1 : 0) + (d < -4 ? 2 : 0) - (a == 0 ? 1 : 0);
				for (int y = -2; y <= top; y++) {
					boolean eye = d >= -1 && y >= 4 && y <= 5 && (Math.abs(a) == 2 || Math.abs(a) == 3);
					boolean mouth = d >= -2 && y <= 1 && y >= 0 && Math.abs(a) <= 1 || d >= -1 && y == 0 && Math.abs(a) <= 3;
					BlockPos pos = origin.relative(right, a).relative(face, d).atY(ground + y);
					if (eye || mouth) {
						level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
					} else {
						bone(level, pos);
					}
				}
			}
		}
		BlockPos crown = origin.relative(right, -4).relative(face, -7);
		SiftOutcropFeature.crown(level, random, crown.atY(ground + 10), 3, 3);
	}

	private static void bone(WorldGenLevel level, BlockPos pos) {
		level.setBlock(pos, FracturiaBlocks.HUMBLER_BONE.defaultBlockState(), 2);
	}
}
