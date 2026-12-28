package com.norako.fracturia.dimension.sift.entity.monarch;

import com.norako.fracturia.registry.FracturiaEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Monarch Echo : le reflet spectral du Monarch. Il attaque comme lui, deux fois moins fort, et disparaît avec lui. */
public final class MonarchEcho extends MonarchBody {
	private static final double MAX_HEALTH = 100.0;
	private static final float POWER = 0.5F;

	/** Il s'écarte de 5,5 blocs en se détachant. */
	private static final int SLIDE_TICKS = 14;
	private static final double SLIDE = 5.5;

	private @Nullable Monarch monarch;
	/** Vrai s'il s'efface avec le Monarch, au lieu d'avoir été vaincu. */
	private boolean fading;

	public MonarchEcho(EntityType<? extends MonarchEcho> type, Level level) {
		super(type, level, MonarchBossBar.ECHO);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return attributes(MAX_HEALTH);
	}

	static MonarchEcho tearFrom(ServerLevel level, Monarch monarch) {
		MonarchEcho echo = new MonarchEcho(FracturiaEntities.MONARCH_ECHO, level);
		echo.monarch = monarch;
		echo.snapTo(monarch.getX(), monarch.getY(), monarch.getZ(), monarch.yBodyRot, 0.0F);
		echo.face(monarch.yBodyRot);
		echo.setTarget(monarch.getTarget());
		echo.begin(MonarchAction.EMERGE);
		level.addFreshEntity(echo);
		return echo;
	}

	@Override
	float power() {
		return POWER;
	}

	@Override
	@Nullable MonarchBody healed() {
		return monarch;
	}

	@Override
	@Nullable MonarchBody partner() {
		return monarch;
	}

	/** Un reflet sans son Monarch n'existe pas. */
	@Override
	protected void tickServer(ServerLevel level) {
		if (monarch == null || monarch.isRemoved()) {
			discard();
		} else if (getTarget() == null) {
			setTarget(monarch.getTarget());
		}
	}

	@Override
	protected void tickAction(ServerLevel level, MonarchAction action) {
		super.tickAction(level, action);
		if (action == MonarchAction.EMERGE && actionTicks() <= SLIDE_TICKS) {
			float left = 1.0F - (actionTicks() - 1.0F) / SLIDE_TICKS;
			// De plus en plus lentement : la somme de ces pas vaut SLIDE
			Vec3 aside = Vec3.directionFromRotation(0.0F, yBodyRot - 90.0F).scale(SLIDE * 2.0 * left / (SLIDE_TICKS + 1));
			setDeltaMovement(aside.x, getDeltaMovement().y, aside.z);
		}
	}

	@Override
	protected boolean isUntouchable() {
		return action() == MonarchAction.EMERGE || monarch == null;
	}

	/** Le Monarch meurt : son reflet s'efface en même temps que lui. */
	void fade() {
		fading = true;
		kill((ServerLevel) level());
	}

	@Override
	public void die(DamageSource source) {
		super.die(source);
		if (!fading && monarch != null) {
			monarch.echoFell();
		}
	}

	@Override
	protected void tickDying(ServerLevel level, int ticks) {
		if (ticks == 1) {
			playSound(SoundEvents.ILLUSIONER_DEATH, 3.0F, 0.6F);
		}
		level.sendParticles(ParticleTypes.SCULK_SOUL, getX(), getY() + 2.5, getZ(), 1, 0.9, 1.4, 0.9, 0.04);
	}

	@Override
	protected boolean shouldDropLoot(ServerLevel level) {
		return false;
	}
}
