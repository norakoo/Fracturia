package com.norako.fracturia.corruption.ability;

import com.norako.fracturia.entity.projectile.CorruptedWeb;
import com.norako.fracturia.registry.FracturiaEffects;
import java.util.EnumSet;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;

/** L'araignée s'arrête, vise une seconde, puis tire une toile. Le joueur a le temps d'esquiver. */
public final class WebShotGoal extends Goal {
	private static final double MIN_RANGE = 4.0;
	private static final double MAX_RANGE = 16.0;
	private static final int AIM_TICKS = 20;
	/** Temps entre deux tirs (8 secondes). */
	private static final int COOLDOWN = 160;
	private static final float SPEED = 1.4f;
	private static final float INACCURACY = 2.0f;

	private final Mob mob;
	private int aiming;
	private int nextShot;

	public WebShotGoal(Mob mob) {
		this.mob = mob;
		this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	@Override
	public boolean canUse() {
		LivingEntity target = mob.getTarget();
		if (target == null || mob.tickCount < nextShot || target.hasEffect(FracturiaEffects.WEBBED)) {
			return false;
		}
		double distance = mob.distanceTo(target);
		return distance >= MIN_RANGE && distance <= MAX_RANGE && mob.getSensing().hasLineOfSight(target);
	}

	@Override
	public boolean canContinueToUse() {
		return aiming > 0 && mob.getTarget() != null;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		aiming = AIM_TICKS;
		mob.getNavigation().stop();
		mob.playSound(SoundEvents.SCULK_CLICKING, 1.5f, 0.6f);
	}

	@Override
	public void tick() {
		LivingEntity target = mob.getTarget();
		if (target == null) {
			return;
		}
		mob.getLookControl().setLookAt(target, 30.0f, 30.0f);
		if (--aiming == 0) {
			shoot(target);
			nextShot = mob.tickCount + COOLDOWN;
		}
	}

	private void shoot(LivingEntity target) {
		CorruptedWeb web = new CorruptedWeb(mob.level(), mob);
		double x = target.getX() - web.getX();
		double z = target.getZ() - web.getZ();
		// On vise un peu au-dessus pour compenser la chute de la toile.
		double y = target.getY(0.5) - web.getY() + Math.sqrt(x * x + z * z) * 0.1;
		web.shoot(x, y, z, SPEED, INACCURACY);
		mob.level().addFreshEntity(web);
		mob.playSound(SoundEvents.LLAMA_SPIT, 1.0f, 0.6f);
	}
}
