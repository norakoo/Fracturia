package com.norako.fracturia.dimension.sift.entity.echo_golem;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/** Cherche où un Echo Golem caché sous terre peut ressortir. */
final class EchoGolemBurrow {
	private static final int ATTEMPTS = 24;
	private static final float MIN_DISTANCE = 9.0F;
	private static final float MAX_DISTANCE = 16.0F;
	/** À quel point il peut s'écarter de la direction de son groupe, en radians. */
	private static final float SPREAD = 0.6F;
	/** Il peut remonter ou descendre d'autant de blocs. */
	private static final int HEIGHT = 8;

	private EchoGolemBurrow() {
	}

	/** Un sol plein avec assez de place au-dessus, ou rien : il ressort alors là où il a plongé. */
	static Optional<Vec3> findExit(ServerLevel level, WildEchoGolem golem, float angle) {
		for (int i = 0; i < ATTEMPTS; i++) {
			// Si cette direction est bouchée, il finit par les essayer toutes
			float spread = SPREAD + Mth.PI * i / ATTEMPTS;
			float way = angle + Mth.nextFloat(golem.getRandom(), -spread, spread);
			float distance = Mth.nextFloat(golem.getRandom(), MIN_DISTANCE, MAX_DISTANCE);
			BlockPos start = BlockPos.containing(golem.getX() + Mth.cos(way) * distance, golem.getY(), golem.getZ() + Mth.sin(way) * distance);
			if (!level.isLoaded(start)) {
				continue;
			}
			for (int step = 0; step <= 2 * HEIGHT; step++) {
				// 0, 1, -1, 2, -2… : le sol le plus proche de sa hauteur
				BlockPos pos = start.above(step % 2 == 0 ? -step / 2 : step / 2 + 1);
				if (isExit(level, golem, pos)) {
					return Optional.of(Vec3.atBottomCenterOf(pos));
				}
			}
		}
		return Optional.empty();
	}

	private static boolean isExit(ServerLevel level, WildEchoGolem golem, BlockPos pos) {
		return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)
			&& level.getFluidState(pos).isEmpty()
			&& level.noCollision(golem.getType().getSpawnAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5));
	}
}
