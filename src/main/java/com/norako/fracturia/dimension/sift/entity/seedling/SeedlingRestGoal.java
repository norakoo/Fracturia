package com.norako.fracturia.dimension.sift.entity.seedling;

import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;

/** De temps en temps, il s'assoit et ne fait plus rien. */
final class SeedlingRestGoal extends Goal {
	/** Une chance sur tant, à chaque essai (dix par seconde). */
	private static final int RARITY = 300;
	private static final int MIN_TICKS = 160;
	private static final int MAX_TICKS = 400;

	private final Seedling seedling;
	private long end;

	SeedlingRestGoal(Seedling seedling) {
		this.seedling = seedling;
		setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		return seedling.getTarget() == null && seedling.onGround() && !seedling.isInWater() && seedling.action() == SeedlingAction.NONE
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
