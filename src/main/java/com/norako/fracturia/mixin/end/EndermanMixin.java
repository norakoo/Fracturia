package com.norako.fracturia.mixin.end;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.norako.fracturia.dimension.end.entity.enderman.EndermanAction;
import com.norako.fracturia.dimension.end.entity.enderman.EndermanCombat;
import com.norako.fracturia.dimension.end.entity.enderman.EndermanTeleport;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Branche les mouvements de Fracturia sur tous les Endermans. */
@Mixin(Enderman.class)
abstract class EndermanMixin extends Monster {
	/** Durée de l'animation de mort (2,8 secondes). */
	@Unique
	private static final int FRACTURIA$DEATH = 56;

	@Unique
	private final EndermanCombat fracturia$combat = new EndermanCombat((Enderman) (Object) this);

	private EndermanMixin(EntityType<? extends Monster> type, Level level) {
		super(type, level);
	}

	@Override
	public void tick() {
		super.tick();
		if (level() instanceof ServerLevel level) {
			fracturia$combat.tick(level, super::doHurtTarget);
		}
	}

	/** Le coup du jeu blesse tout de suite : celui-ci commence un mouvement, qui blessera à l'impact. */
	@Override
	public boolean doHurtTarget(ServerLevel level, Entity target) {
		return fracturia$combat.attack(target);
	}

	@WrapMethod(method = "hurtServer")
	private boolean fracturia$interrupt(ServerLevel level, DamageSource source, float damage, Operation<Boolean> original) {
		fracturia$combat.letGo();
		boolean hurt = original.call(level, source, damage);
		if (hurt) {
			fracturia$combat.onHurt(level);
		}
		return hurt;
	}

	@WrapMethod(method = "teleport(DDD)Z")
	private boolean fracturia$rememberTeleport(double x, double y, double z, Operation<Boolean> original) {
		Vec3 from = position();
		boolean moved = original.call(x, y, z);
		if (moved) {
			EndermanAction.end((Enderman) (Object) this);
			EndermanTeleport.record((Enderman) (Object) this, from);
		}
		return moved;
	}

	@Override
	protected boolean isImmobile() {
		return super.isImmobile() || EndermanAction.isHelpless((Enderman) (Object) this);
	}

	/** Laisse à l'animation de mort le temps de finir. */
	@Override
	protected void tickDeath() {
		deathTime++;
		if (deathTime >= FRACTURIA$DEATH && level() instanceof ServerLevel level && !isRemoved()) {
			level.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY(0.6), getZ(), 60, 0.1, 0.9, 0.1, 0.06);
			remove(RemovalReason.KILLED);
		}
	}
}
