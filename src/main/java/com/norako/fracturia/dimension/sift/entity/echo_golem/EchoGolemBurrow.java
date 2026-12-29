package com.norako.fracturia.dimension.sift.entity.echo_golem;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/** Cherche où un Echo Golem peut sortir de terre. */
public final class EchoGolemBurrow {
	private static final int ATTEMPTS = 24;
	/** À quel point il peut s'écarter de la direction demandée, en radians. */
	private static final float SPREAD = 0.6F;
	/** Il peut remonter ou descendre d'autant de blocs. */
	private static final int HEIGHT = 8;

	private EchoGolemBurrow() {
	}

	/** Un sol plein à cette distance de la créature, avec assez de place au-dessus pour elle, ou rien. */
	public static Optional<Vec3> findExit(ServerLevel level, Mob mob, float angle, float minDistance, float maxDistance) {
		for (int i = 0; i < ATTEMPTS; i++) {
			// Si cette direction est bouchée, il finit par les essayer toutes
			float spread = SPREAD + Mth.PI * i / ATTEMPTS;
			float way = angle + Mth.nextFloat(mob.getRandom(), -spread, spread);
			float distance = Mth.nextFloat(mob.getRandom(), minDistance, maxDistance);
			BlockPos start = BlockPos.containing(mob.getX() + Mth.cos(way) * distance, mob.getY(), mob.getZ() + Mth.sin(way) * distance);
			if (!level.isLoaded(start)) {
				continue;
			}
			for (int step = 0; step <= 2 * HEIGHT; step++) {
				// 0, 1, -1, 2, -2… : le sol le plus proche de sa hauteur
				BlockPos pos = start.above(step % 2 == 0 ? -step / 2 : step / 2 + 1);
				if (isExit(level, mob, pos)) {
					return Optional.of(Vec3.atBottomCenterOf(pos));
				}
			}
		}
		return Optional.empty();
	}

	private static boolean isExit(ServerLevel level, Mob mob, BlockPos pos) {
		return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)
			&& level.getFluidState(pos).isEmpty()
			&& level.noCollision(mob.getType().getSpawnAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5));
	}
}
