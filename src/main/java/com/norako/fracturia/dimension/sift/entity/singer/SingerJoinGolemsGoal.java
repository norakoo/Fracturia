package com.norako.fracturia.dimension.sift.entity.singer;

import com.norako.fracturia.dimension.sift.entity.echo_golem.EchoRefuge;
import com.norako.fracturia.dimension.sift.entity.echo_golem.WildEchoGolem;
import net.minecraft.world.entity.ai.goal.Goal;
import org.jspecify.annotations.Nullable;

import java.util.EnumSet;

/** Quand ses golems sont trop loin, le Singer les rejoint et s'installe là où ils vivent. */
final class SingerJoinGolemsGoal extends Goal {
	private static final double SEARCH_RANGE = 40.0;
	private static final double TOO_FAR = 12.0;
	private static final double CLOSE = 5.0;
	private static final double SPEED = 1.15;
	/** Un essai sur tant : inutile de chercher à chaque fois. */
	private static final int RARITY = 20;
	private static final int REPATH = 20;

	private final Singer singer;
	private @Nullable WildEchoGolem golem;
	private int repath;

	SingerJoinGolemsGoal(Singer singer) {
		this.singer = singer;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		if (singer.getRandom().nextInt(RARITY) != 0) {
			return false;
		}
		golem = EchoRefuge.nearestGolem(singer, SEARCH_RANGE);
		return golem != null && singer.distanceTo(golem) > TOO_FAR;
	}

	@Override
	public boolean canContinueToUse() {
		return golem != null && golem.isAlive() && !golem.action().isHiding() && singer.distanceTo(golem) > CLOSE && (repath > 0 || !singer.getNavigation().isDone());
	}

	@Override
	public void start() {
		repath = 0;
		singer.settle(golem.blockPosition());
	}

	@Override
	public void tick() {
		singer.getLookControl().setLookAt(golem);
		if (--repath <= 0) {
			repath = singer.getNavigation().moveTo(golem, SPEED) ? REPATH : 0;
		}
	}

	@Override
	public void stop() {
		singer.getNavigation().stop();
		golem = null;
	}
}
