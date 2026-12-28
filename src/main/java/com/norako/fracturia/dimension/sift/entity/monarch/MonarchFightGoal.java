package com.norako.fracturia.dimension.sift.entity.monarch;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;

/** Il avance lentement vers sa cible et choisit une attaque selon la distance. */
final class MonarchFightGoal extends Goal {
	private static final double SPEED = 0.74;
	private static final double STOP_DISTANCE = 2.6;
	private static final int PATH_INTERVAL = 6;
	private static final double MAX_HEIGHT = 5.0;

	/** Une attaque : à quelles distances elle sert, et combien de ticks il attend avant de la refaire. */
	private record Choice(MonarchAction action, double min, double max, int interval) {
	}

	private static final List<Choice> CHOICES = List.of(
		new Choice(MonarchAction.HEEL_STOMP, 0.0, 4.0, 120),
		new Choice(MonarchAction.CALAMITY_COMBO, 0.0, 6.0, 260),
		new Choice(MonarchAction.HOVER_LOOP, 3.5, 9.5, 220),
		new Choice(MonarchAction.DASH_STRIKE, 5.0, 12.0, 180));
	/** Temps de repos entre deux attaques, en ticks. Seul, il attend moins que quand ils sont deux. */
	private static final int REST = 26;
	private static final int REST_TOGETHER = 48;
	/** Quand l'autre vient d'attaquer, il lui laisse ce temps d'avance. */
	private static final int TURN_TICKS = 34;

	private final MonarchBody monarch;
	private final Map<MonarchAction, Integer> ready = new EnumMap<>(MonarchAction.class);
	private int nextAttack;
	private int nextPath;

	MonarchFightGoal(MonarchBody monarch) {
		this.monarch = monarch;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		LivingEntity target = monarch.getTarget();
		return target != null && target.isAlive();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		monarch.setAggressive(true);
		nextAttack = Math.max(nextAttack, monarch.tickCount + REST / 2);
	}

	@Override
	public void stop() {
		monarch.setAggressive(false);
		monarch.getNavigation().stop();
	}

	/** N'est pas appelé pendant ses actions : il ne reprend la main qu'une fois son attaque finie. */
	@Override
	public void tick() {
		LivingEntity target = monarch.getTarget();
		if (target == null) {
			return;
		}
		monarch.getLookControl().setLookAt(target, 30.0F, 30.0F);
		double distance = monarch.position().vectorTo(target.position()).horizontalDistance();
		if (monarch.tickCount >= nextAttack && attack(target, distance)) {
			return;
		}
		if (distance <= STOP_DISTANCE) {
			monarch.getNavigation().stop();
			monarch.turnTo(target, 6.0F);
		} else if (monarch.tickCount >= nextPath) {
			nextPath = monarch.tickCount + PATH_INTERVAL;
			monarch.getNavigation().moveTo(target, SPEED);
		}
	}

	private boolean attack(LivingEntity target, double distance) {
		MonarchBody partner = monarch.partner();
		if (partner != null && partner.action() != MonarchAction.NONE && partner.actionTicks() < TURN_TICKS) {
			return false;
		}
		if (monarch.hasOtherPlans() || !monarch.onGround() || Math.abs(target.getY() - monarch.getY()) > MAX_HEIGHT || !monarch.hasLineOfSight(target)) {
			return false;
		}
		int now = monarch.tickCount;
		List<Choice> possible = new ArrayList<>();
		for (Choice choice : CHOICES) {
			if (distance >= choice.min && distance <= choice.max && now >= ready.getOrDefault(choice.action, 0)) {
				possible.add(choice);
			}
		}
		if (possible.isEmpty()) {
			return false;
		}
		Choice choice = possible.get(monarch.getRandom().nextInt(possible.size()));
		ready.put(choice.action, now + choice.interval);
		nextAttack = now + choice.action.ticks() + (partner == null ? REST : REST_TOGETHER);
		monarch.attack(choice.action, target);
		return true;
	}
}
