package com.norako.fracturia.sift.ritual;

import com.norako.fracturia.registry.FracturiaBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Fait pousser la membrane dans le cadre du portail, depuis ses bords jusqu'à son centre.
 */
public final class SiftOpening {
	private static final int GROWTH_TICKS = 80;
	/** Décalage au hasard de chaque bloc, pour que le bord de la membrane soit irrégulier. */
	private static final int JITTER_TICKS = 16;
	public static final int DURATION = GROWTH_TICKS + JITTER_TICKS;

	private SiftOpening() {
	}

	/** Place les blocs qui doivent apparaître à cet instant. Renvoie faux si le cadre n'est pas entièrement chargé. */
	public static boolean grow(ServerLevel level, List<BlockPos> slots, int ticks) {
		BoundingBox frame = SiftAltar.frame(level, slots).orElse(null);
		if (frame == null || !level.hasChunksAt(frame.minX(), frame.minZ(), frame.maxX(), frame.maxZ())) {
			return false;
		}

		boolean alongX = frame.getXSpan() > frame.getZSpan();
		int width = Math.max(frame.getXSpan(), frame.getZSpan()) - 1;
		int height = frame.getYSpan() - 1;
		Direction.Axis axis = alongX ? Direction.Axis.X : Direction.Axis.Z;
		for (int side = 1; side < width; side++) {
			for (int up = 1; up < height; up++) {
				BlockPos pos = new BlockPos(frame.minX() + (alongX ? side : 0), frame.minY() + up, frame.minZ() + (alongX ? 0 : side));
				if (appearsAt(pos, side, width, up, height) == ticks && level.getBlockState(pos).canBeReplaced()) {
					level.setBlockAndUpdate(pos, FracturiaBlocks.SIFT_MEMBRANE.stateAt(level, pos, axis));
					level.playSound(null, pos, SoundEvents.SCULK_BLOCK_SPREAD, SoundSource.BLOCKS, 1.0F, 0.7F);
				}
			}
		}
		return true;
	}

	/** 0 au bord du cadre, puis de plus en plus tard en approchant du centre. */
	private static int appearsAt(BlockPos pos, int side, int width, int up, int height) {
		double fromSides = (Math.min(side, width - side) - 1) / (width / 2.0 - 1.0);
		double fromEnds = (Math.min(up, height - up) - 1) / (height / 2.0 - 1.0);
		int jitter = (int) Math.floorMod(Mth.getSeed(pos) >> 8, (long) JITTER_TICKS);
		return Mth.floor(Math.min(fromSides, fromEnds) * (GROWTH_TICKS - 1)) + jitter;
	}
}
