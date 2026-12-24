package com.norako.fracturia.dimension.sift.entity.seedling;

import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;

/** Au hasard, quand il ne va nulle part, il s'assoit au lieu de rester debout. */
final class SeedlingRestGoal extends Goal {
	/** Une chance sur tant, à chaque essai (dix par seconde). */
	private static final int RARITY = 80;
	private static final int MIN_TICKS = 120;
	private static final int MAX_TICKS = 300;

	private final Seedling seedling;
	private long end;

	SeedlingRestGoal(Seedling seedling) {
		this.seedling = seedling;
		setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		return seedling.getTarget() == null && seedling.getNavigation().isDone() && seedling.onGround() && !seedling.isInWater() && seedling.action() == SeedlingAction.NONE
			&& seedling.getRandom().nextInt(RARITY) == 0;
	}

	@Override
	public boolean canContinueToUse() {
		return seedling.action() == SeedlingAction.SIT && seedling.getTarget() == null && seedling.onGround() && seedling.level().getGameTime() < end;
	}

	@Override
	public void start() {
		end = seedling.level().getGameTime() + seedling.getRandom().nextIntBetweenInclusive(MIN_TICKS, MAX_TICKS);
		seedling.getNavigation().stop();
		seedling.begin(SeedlingAction.SIT);
	}

	@Override
	public void stop() {
		if (seedling.action() == SeedlingAction.SIT) {
			seedling.begin(SeedlingAction.NONE);
		}
	}
}
