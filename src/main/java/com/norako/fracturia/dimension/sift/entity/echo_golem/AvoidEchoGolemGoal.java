package com.norako.fracturia.dimension.sift.entity.echo_golem;

import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** Une créature hostile qui entre dans le refuge d'un Echo Golem s'en éloigne aussitôt. */
final class AvoidEchoGolemGoal extends Goal {
	private static final double SPEED = 1.2;
	private static final int DISTANCE = 16;
	private static final int HEIGHT = 7;

	private final PathfinderMob mob;

	AvoidEchoGolemGoal(PathfinderMob mob) {
		this.mob = mob;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		WildEchoGolem golem = EchoRefuge.isSummoned(mob) ? null : EchoRefuge.guardian(mob);
		if (golem == null) {
			return false;
		}
		Vec3 away = DefaultRandomPos.getPosAway(mob, DISTANCE, HEIGHT, golem.position());
		return away != null && golem.distanceToSqr(away) > golem.distanceToSqr(mob) && mob.getNavigation().moveTo(away.x, away.y, away.z, SPEED);
	}

	@Override
	public boolean canContinueToUse() {
		return !mob.getNavigation().isDone();
	}

	@Override
	public void stop() {
		mob.getNavigation().stop();
	}
}
