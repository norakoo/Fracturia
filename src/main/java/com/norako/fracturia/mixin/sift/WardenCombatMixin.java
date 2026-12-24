package com.norako.fracturia.mixin.sift;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.norako.fracturia.dimension.sift.entity.warden.WardenAction;
import com.norako.fracturia.dimension.sift.entity.warden.WardenCombat;
import com.norako.fracturia.dimension.sift.entity.warden.WardenDeath;
import com.norako.fracturia.dimension.sift.entity.warden.WardenHeart;
import com.norako.fracturia.dimension.sift.entity.warden.WardenMove;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Branche le combat de Fracturia sur tous les Wardens. */
@Mixin(Warden.class)
abstract class WardenCombatMixin extends Monster {
	@Unique
	private final WardenCombat fracturia$combat = new WardenCombat((Warden) (Object) this);
	@Unique
	private boolean fracturia$wasUnderground;

	private WardenCombatMixin(EntityType<? extends Monster> type, Level level) {
		super(type, level);
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void fracturia$tick(CallbackInfo info) {
		Warden warden = (Warden) (Object) this;
		if (level() instanceof ServerLevel level) {
			fracturia$combat.tick(level);
		} else {
			fracturia$throwDirt(warden);
		}
		boolean underground = WardenAction.isUnderground(warden);
		if (underground != fracturia$wasUnderground) {
			fracturia$wasUnderground = underground;
			refreshDimensions();
		}
	}

	/** Le coup du jeu blesse tout de suite : celui-ci commence une attaque, qui blessera à l'impact. */
	@Inject(method = "doHurtTarget", at = @At("HEAD"), cancellable = true)
	private void fracturia$attack(ServerLevel level, Entity target, CallbackInfoReturnable<Boolean> info) {
		info.setReturnValue(target instanceof LivingEntity enemy && fracturia$combat.attack(level, enemy));
	}

	@WrapMethod(method = "hurtServer")
	private boolean fracturia$weakPoint(ServerLevel level, DamageSource source, float damage, Operation<Boolean> original) {
		Warden warden = (Warden) (Object) this;
		WardenAction action = WardenAction.of(warden);
		boolean heart = WardenHeart.isHitBy(warden, source);
		boolean weak = heart || action != null && action.move() == WardenMove.STUN;
		boolean hurt = original.call(level, source, weak ? damage * WardenHeart.WEAKNESS : damage);
		if (hurt && heart && damage >= WardenHeart.MIN_DAMAGE) {
			fracturia$combat.stun(level);
		}
		return hurt;
	}

	@ModifyReturnValue(method = "isDiggingOrEmerging", at = @At("RETURN"))
	private boolean fracturia$underground(boolean vanilla) {
		return vanilla || WardenAction.isUnderground((Warden) (Object) this);
	}

	@Override
	protected boolean isImmobile() {
		return super.isImmobile() || WardenAction.isHelpless((Warden) (Object) this);
	}

	/** Laisse à l'animation de mort le temps de finir. */
	@Override
	protected void tickDeath() {
		deathTime++;
		if (level() instanceof ServerLevel level) {
			WardenDeath.tick(level, (Warden) (Object) this, deathTime);
			if (deathTime >= WardenDeath.DURATION && !isRemoved()) {
				remove(RemovalReason.KILLED);
			}
		}
	}

	/** La terre vole quand il creuse, ressort, ou s'enfonce après sa mort. */
	@Unique
	private void fracturia$throwDirt(Warden warden) {
		WardenAction action = WardenAction.of(warden);
		int elapsed = action == null ? 0 : action.elapsed(warden);
		boolean digging = action != null && (action.move() == WardenMove.BURROW && elapsed > 10 || action.move() == WardenMove.SURFACE && elapsed < 26);
		if (!digging && deathTime < WardenDeath.SINK) {
			return;
		}
		BlockState ground = getBlockStateOn();
		if (ground.isAir()) {
			return;
		}
		for (int i = 0; i < 20; i++) {
			level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, ground), getX() + Mth.nextDouble(random, -0.9, 0.9), getY() + 0.05,
				getZ() + Mth.nextDouble(random, -0.9, 0.9), 0.0, 0.1, 0.0);
		}
	}
}
