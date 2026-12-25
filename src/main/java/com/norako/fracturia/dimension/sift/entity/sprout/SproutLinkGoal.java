package com.norako.fracturia.dimension.sift.entity.sprout;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/** Reste près d'un Sifter et le renforce dès qu'il se bat ou qu'il est blessé. Très rarement, il va plutôt fouetter la cible. */
final class SproutLinkGoal extends Goal {
	private static final double FOLLOW_SPEED = 1.3;
	/** Il se rapproche au-delà de la première distance, et s'arrête à la seconde. */
	private static final double TOO_FAR = 6.0;
	private static final double CLOSE_ENOUGH = 3.5;

	private static final float WHIP_CHANCE = 0.1F;
	private static final double WHIP_RANGE = 10.0;

	private static final int SEARCH_INTERVAL = 10;
	private static final int PATH_INTERVAL = 10;

	private final Sprout sprout;
	private Mob ally;
	private int nextSearch;
	private int nextPath;

	SproutLinkGoal(Sprout sprout) {
		this.sprout = sprout;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		search();
		return ally != null;
	}

	@Override
	public boolean canContinueToUse() {
		return canUse();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void stop() {
		ally = null;
		sprout.getNavigation().stop();
	}

	private void search() {
		if (sprout.tickCount >= nextSearch || ally != null && !ally.isAlive()) {
			nextSearch = sprout.tickCount + SEARCH_INTERVAL;
			ally = sprout.findAlly();
		}
	}

	@Override
	public void tick() {
		if (ally == null) {
			return;
		}
		sprout.getLookControl().setLookAt(ally, 30.0F, 30.0F);
		if (sprout.canLink(ally)) {
			support();
		} else {
			follow();
		}
	}

	private void support() {
		sprout.getNavigation().stop();
		LivingEntity target = sprout.getTarget();
		if (target != null && sprout.distanceTo(target) <= WHIP_RANGE && sprout.getRandom().nextFloat() < WHIP_CHANCE) {
			sprout.chooseWhip();
		} else {
			sprout.link(ally);
		}
	}

	private void follow() {
		double distance = sprout.distanceTo(ally);
		if (distance <= CLOSE_ENOUGH) {
			sprout.getNavigation().stop();
		} else if (distance > TOO_FAR && sprout.tickCount >= nextPath) {
			nextPath = sprout.tickCount + PATH_INTERVAL;
			sprout.getNavigation().moveTo(ally, FOLLOW_SPEED);
		}
	}
}
