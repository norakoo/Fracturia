package com.norako.fracturia.dimension.sift.ritual;

import com.norako.fracturia.registry.FracturiaBlocks;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Ouvre le portail : le Sculk qui couvre le cadre se brise, puis la membrane pousse des bords jusqu'au centre.
 */
public final class SiftOpening {
	private static final int GROWTH_TICKS = 80;
	/** Décalage au hasard de chaque bloc, pour que le bord de la membrane soit irrégulier. */
	private static final int JITTER_TICKS = 16;
	/** Un instant de plus que la pousse, pour combler les trous à la fin. */
	public static final int DURATION = GROWTH_TICKS + JITTER_TICKS + 1;
	/** Le Sculk des Ancient Cities, qui peut avoir envahi le cadre. */
	private static final Set<Block> SCULK = Set.of(Blocks.SCULK, Blocks.SCULK_VEIN, Blocks.SCULK_SENSOR,
		Blocks.CALIBRATED_SCULK_SENSOR, Blocks.SCULK_SHRIEKER, Blocks.SCULK_CATALYST);

	private SiftOpening() {
	}

	/** Fait avancer l'ouverture d'un instant. Renvoie faux si le cadre n'est pas entièrement chargé. */
	public static boolean grow(ServerLevel level, List<BlockPos> slots, int ticks) {
		BoundingBox frame = SiftAltar.frame(level, slots).orElse(null);
		if (frame == null || !level.hasChunksAt(frame.minX() - 1, frame.minZ() - 1, frame.maxX() + 1, frame.maxZ() + 1)) {
			return false;
		}
		// À la fin, on recommence sur tout le cadre : du Sculk a pu repousser, ou le portail dater d'une ancienne version.
		boolean last = ticks == DURATION;
		if (ticks == 0 || last) {
			breakSculk(level, frame);
		}
		placeMembrane(level, frame, appearance -> last || appearance == ticks);
		return true;
	}

	private static boolean isSculk(BlockState state) {
		return SCULK.contains(state.getBlock());
	}

	/** Brise le Sculk dans le cadre et juste autour. Dans le mur, il est remplacé pour ne pas laisser de trou. */
	private static void breakSculk(ServerLevel level, BoundingBox frame) {
		boolean alongX = isAlongX(frame);
		for (BlockPos pos : BlockPos.betweenClosed(frame.minX() - 1, frame.minY() - 1, frame.minZ() - 1,
			frame.maxX() + 1, frame.maxY() + 1, frame.maxZ() + 1)) {
			BlockState state = level.getBlockState(pos);
			if (!isSculk(state)) {
				continue;
			}
			level.destroyBlock(pos, false);
			boolean inOpening = pos.getY() > frame.minY() && pos.getY() < frame.maxY()
				&& (alongX ? pos.getX() > frame.minX() && pos.getX() < frame.maxX() : pos.getZ() > frame.minZ() && pos.getZ() < frame.maxZ());
			if (state.is(Blocks.SCULK) && !inOpening) {
				level.setBlockAndUpdate(pos, Blocks.DEEPSLATE_TILES.defaultBlockState());
			}
		}
	}

	/** Place les blocs de membrane dont le moment d'apparition est choisi. */
	private static void placeMembrane(ServerLevel level, BoundingBox frame, Predicate<Integer> appearance) {
		boolean alongX = isAlongX(frame);
		Direction.Axis axis = alongX ? Direction.Axis.X : Direction.Axis.Z;
		int width = Math.max(frame.getXSpan(), frame.getZSpan()) - 1;
		int height = frame.getYSpan() - 1;
		for (int side = 1; side < width; side++) {
			for (int up = 1; up < height; up++) {
				BlockPos pos = new BlockPos(frame.minX() + (alongX ? side : 0), frame.minY() + up, frame.minZ() + (alongX ? 0 : side));
				if (!appearance.test(appearsAt(pos, side, width, up, height))) {
					continue;
				}
				BlockState state = level.getBlockState(pos);
				BlockState membrane = FracturiaBlocks.SIFT_MEMBRANE.stateAt(level, pos, axis);
				if (state != membrane && (state.canBeReplaced() || state.is(FracturiaBlocks.SIFT_MEMBRANE) || isSculk(state))) {
					level.setBlockAndUpdate(pos, membrane);
					level.playSound(null, pos, SoundEvents.SCULK_BLOCK_SPREAD, SoundSource.BLOCKS, 1.0F, 0.7F);
				}
			}
		}
	}

	private static boolean isAlongX(BoundingBox frame) {
		return frame.getXSpan() > frame.getZSpan();
	}

	/** 0 au bord du cadre, puis de plus en plus tard en approchant du centre. */
	private static int appearsAt(BlockPos pos, int side, int width, int up, int height) {
		double fromSides = (Math.min(side, width - side) - 1) / (width / 2.0 - 1.0);
		double fromEnds = (Math.min(up, height - up) - 1) / (height / 2.0 - 1.0);
		int jitter = (int) Math.floorMod(Mth.getSeed(pos) >> 8, (long) JITTER_TICKS);
		return Mth.floor(Math.min(fromSides, fromEnds) * (GROWTH_TICKS - 1)) + jitter;
	}
}
