package com.norako.fracturia.dimension.sift.ritual;

import com.norako.fracturia.registry.FracturiaBlocks;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Retrouve l'autel autour d'un joueur : les 8 ardoises sonores, rangées de gauche à droite
 * pour quelqu'un qui regarde le cadre du portail.
 */
public final class SiftAltar {
	public static final int SLOTS = 8;
	/** Distance maximale entre le joueur et l'autel pour que la corne soit entendue. */
	private static final int RANGE = 20;
	private static final int HEIGHT = 10;
	/** Distance maximale entre la première ardoise trouvée et les autres, puis le cadre. */
	private static final int SIZE = 16;
	private static final int FRAME_HEIGHT = 24;

	private SiftAltar() {
	}

	/** Les 8 ardoises de l'autel le plus proche, ou rien si l'autel est absent ou incomplet. */
	public static Optional<List<BlockPos>> find(Level level, BlockPos center) {
		List<BlockPos> found = blocksAround(level, center, RANGE, HEIGHT, HEIGHT, true);
		Optional<BlockPos> nearest = found.stream().min(Comparator.comparingDouble(pos -> pos.distSqr(center)));
		if (nearest.isEmpty()) {
			return Optional.empty();
		}

		List<BlockPos> slots = blocksAround(level, nearest.get(), SIZE, 0, 0, true);
		List<BlockPos> frame = blocksAround(level, nearest.get(), SIZE, HEIGHT, FRAME_HEIGHT, false);
		if (slots.size() != SLOTS || frame.isEmpty()) {
			return Optional.empty();
		}

		double forwardX = averageX(frame) - averageX(slots);
		double forwardZ = averageZ(frame) - averageZ(slots);
		slots.sort(Comparator.comparingDouble(pos -> pos.getZ() * forwardX - pos.getX() * forwardZ));
		return Optional.of(List.copyOf(slots));
	}

	/** Les limites du cadre en reinforced deepslate, qui se trouve devant les ardoises. */
	public static Optional<BoundingBox> frame(Level level, List<BlockPos> slots) {
		return BoundingBox.encapsulatingPositions(blocksAround(level, slots.get(SLOTS / 2), SIZE, HEIGHT, FRAME_HEIGHT, false));
	}

	private static List<BlockPos> blocksAround(Level level, BlockPos center, int range, int down, int up, boolean slots) {
		List<BlockPos> found = new ArrayList<>();
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-range, -down, -range), center.offset(range, up, range))) {
			if (level.isLoaded(pos) && level.getBlockState(pos).is(slots ? FracturiaBlocks.SONOROUS_DEEPSLATE : Blocks.REINFORCED_DEEPSLATE)) {
				found.add(pos.immutable());
			}
		}
		return found;
	}

	private static double averageX(List<BlockPos> positions) {
		return positions.stream().mapToInt(BlockPos::getX).average().orElse(0.0);
	}

	private static double averageZ(List<BlockPos> positions) {
		return positions.stream().mapToInt(BlockPos::getZ).average().orElse(0.0);
	}
}
