package com.norako.fracturia.dimension.sift.entity.humbler_imago;

import com.norako.fracturia.registry.FracturiaBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Le trou d'où sort un Humbler Imago. Il déchire le voile qui le ferme en arrivant ; à sa mort, la terre s'y effondre et le rebouche peu à peu. */
final class ImagoHole {
	/** Rayon dans lequel on cherche le vide à combler. */
	private static final int REACH = 7;
	/** Épaisseur du bouchon. Plus bas, le trou reste creux. */
	private static final int DEPTH = 6;
	private static final double MOUND_RADIUS = 4.6;
	/** On cherche le voile jusqu'à cette profondeur. */
	private static final int VEIL_DEPTH = 2;

	private final List<BlockPos> toFill = new ArrayList<>();
	private int filled;

	/** @param center le premier bloc d'air au milieu, à la hauteur du sol */
	ImagoHole(ServerLevel level, BlockPos center) {
		for (int down = DEPTH; down >= 1; down--) {
			layer(level, center.below(down), REACH + 0.5);
		}
		if (!toFill.isEmpty()) {
			layer(level, center, MOUND_RADIUS);
			layer(level, center.above(), MOUND_RADIUS / 2.0);
		}
	}

	/** Déchire le voile qui ferme le trou, jusqu'à cette distance du milieu. */
	static void tear(ServerLevel level, BlockPos center, double radius) {
		int reach = (int) Math.ceil(radius);
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-reach, -VEIL_DEPTH, -reach), center.offset(reach, 0, reach))) {
			if (Math.hypot(pos.getX() - center.getX(), pos.getZ() - center.getZ()) <= radius && level.getBlockState(pos).is(FracturiaBlocks.HUMBLER_VEIL)) {
				level.destroyBlock(pos, false);
			}
		}
	}

	/** Les places vides d'une couche, dans le désordre. */
	private void layer(ServerLevel level, BlockPos center, double radius) {
		List<BlockPos> layer = new ArrayList<>();
		int reach = (int) Math.ceil(radius);
		for (int x = -reach; x <= reach; x++) {
			for (int z = -reach; z <= reach; z++) {
				BlockPos pos = center.offset(x, 0, z);
				if (x * x + z * z <= radius * radius && level.getBlockState(pos).canBeReplaced()) {
					layer.add(pos);
				}
			}
		}
		Collections.shuffle(layer);
		toFill.addAll(layer);
	}

	/** Comble le trou jusqu'à cette part, de 0 à 1. */
	void fill(ServerLevel level, float part) {
		int goal = Math.min(toFill.size(), (int) Math.ceil(toFill.size() * part));
		for (; filled < goal; filled++) {
			BlockPos pos = toFill.get(filled);
			BlockState rubble = rubble(level.getRandom());
			level.setBlock(pos, rubble, Block.UPDATE_ALL);
			if (filled % 6 == 0) {
				level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(rubble));
			}
		}
	}

	private static BlockState rubble(RandomSource random) {
		return switch (random.nextInt(8)) {
			case 0 -> FracturiaBlocks.HUMBLER_BONE.defaultBlockState();
			case 1, 2, 3 -> FracturiaBlocks.MUTED_GRAVEL.defaultBlockState();
			default -> FracturiaBlocks.PALESILT.defaultBlockState();
		};
	}
}
