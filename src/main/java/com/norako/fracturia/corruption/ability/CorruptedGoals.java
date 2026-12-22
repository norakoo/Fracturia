package com.norako.fracturia.corruption.ability;

import com.norako.fracturia.corruption.Corruption;
import com.norako.fracturia.corruption.variant.CorruptionAbility;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.pathfinder.PathType;

/** Comportements ajoutés une seule fois à une créature corrompue, selon ses capacités. */
public final class CorruptedGoals {
	/** Distance à laquelle une créature devenue agressive repère un joueur. */
	private static final double AGGRESSIVE_RANGE = 24.0;

	private CorruptedGoals() {
	}

	public static void add(Mob mob, GoalSelector goals, GoalSelector targets) {
		if (Corruption.hasAbility(mob, CorruptionAbility.WEB_SHOT)) {
			goals.addGoal(2, new WebShotGoal(mob));
		}
		if (Corruption.hasAbility(mob, CorruptionAbility.AGGRESSIVE)) {
			targets.addGoal(2, new NearestAttackableTargetGoal<>(mob, Player.class, true,
				(target, level) -> target.distanceToSqr(mob) <= AGGRESSIVE_RANGE * AGGRESSIVE_RANGE));
		}
		if (Corruption.hasAbility(mob, CorruptionAbility.WATERPROOF)) {
			mob.setPathfindingMalus(PathType.WATER, 0.0f);
		}
	}
}
