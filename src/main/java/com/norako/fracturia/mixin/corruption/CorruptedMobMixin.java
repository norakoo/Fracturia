package com.norako.fracturia.mixin.corruption;

import com.norako.fracturia.corruption.Corruption;
import com.norako.fracturia.corruption.ability.CorruptedCall;
import com.norako.fracturia.corruption.ability.CorruptedGoals;
import com.norako.fracturia.corruption.ability.CorruptedHearing;
import com.norako.fracturia.corruption.ability.DarkGaze;
import com.norako.fracturia.corruption.revival.CorruptionRevival;
import com.norako.fracturia.corruption.variant.CorruptionAbility;
import java.util.function.BiConsumer;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gameevent.DynamicGameEventListener;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Comportement des créatures corrompues : résurrection près du Sculk, ouïe, âmes de Sculk qui s'échappent, pas de brûlure au soleil. */
@Mixin(Mob.class)
public abstract class CorruptedMobMixin extends LivingEntity {
	/** Une âme toutes les 15 ticks en moyenne. */
	@Unique
	private static final int FRACTURIA$SOUL_INTERVAL = 15;

	@Unique
	private CorruptedHearing fracturia$hearing;

	/** Les comportements corrompus ont été ajoutés à cette créature. */
	@Unique
	private boolean fracturia$goalsAdded;

	@Shadow
	@Final
	protected GoalSelector goalSelector;

	@Shadow
	@Final
	protected GoalSelector targetSelector;

	protected CorruptedMobMixin(EntityType<? extends LivingEntity> type, Level level) {
		super(type, level);
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void fracturia$tickCorruption(CallbackInfo ci) {
		if (this.isAlive() && CorruptionRevival.isReviving(this)) {
			if (this.level() instanceof ServerLevel level) {
				CorruptionRevival.tick(level, (Mob) (Object) this);
			} else {
				fracturia$envelop();
			}
			return;
		}
		if (!this.isAlive() || !Corruption.isCorrupted(this)) {
			return;
		}
		if (this.level() instanceof ServerLevel level) {
			if (!fracturia$goalsAdded) {
				fracturia$goalsAdded = true;
				CorruptedGoals.add((Mob) (Object) this, this.goalSelector, this.targetSelector);
			}
			if (fracturia$hearing == null && Corruption.hasAbility((Mob) (Object) this, CorruptionAbility.HEARING)) {
				fracturia$hearing = new CorruptedHearing((Mob) (Object) this);
				fracturia$hearing.listener().add(level);
			}
			if (fracturia$hearing != null) {
				fracturia$hearing.tick(level);
			}
			CorruptedCall.tick(level, (Mob) (Object) this);
			DarkGaze.tick(level, (Mob) (Object) this);
		} else if (!this.isInvisible() && this.getRandom().nextInt(FRACTURIA$SOUL_INTERVAL) == 0) {
			this.level().addParticle(ParticleTypes.SCULK_SOUL,
				this.getRandomX(0.6), this.getRandomY(), this.getRandomZ(0.6), 0.0, 0.03, 0.0);
		}
	}

	/** Anneau de Sculk qui se resserre autour du corps au sol, et âmes qui s'en échappent. */
	@Unique
	private void fracturia$envelop() {
		float progress = CorruptionRevival.progress(this, 0.0f);
		double radius = this.getBbWidth() * (2.0 - 1.4 * progress);
		for (int i = 0; i < 3; i++) {
			double angle = this.tickCount * 0.35 + i * Math.TAU / 3.0;
			this.level().addParticle(ParticleTypes.SCULK_CHARGE_POP,
				this.getX() + Math.cos(angle) * radius, this.getY() + 0.1 + progress * this.getBbHeight() * 0.8,
				this.getZ() + Math.sin(angle) * radius, 0.0, 0.02, 0.0);
		}
		this.level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SCULK.defaultBlockState()),
			this.getRandomX(1.0), this.getY() + 0.2, this.getRandomZ(1.0), 0.0, 0.1, 0.0);
		if (this.tickCount % 3 == 0) {
			this.level().addParticle(ParticleTypes.SCULK_SOUL,
				this.getRandomX(1.0), this.getY() + 0.3, this.getRandomZ(1.0), 0.0, 0.05, 0.0);
		}
	}

	/** Suit la créature quand elle change de section, et arrête l'écoute quand elle disparaît. */
	@Override
	public void updateDynamicGameEventListener(BiConsumer<DynamicGameEventListener<?>, ServerLevel> action) {
		super.updateDynamicGameEventListener(action);
		if (fracturia$hearing != null && this.level() instanceof ServerLevel level) {
			action.accept(fracturia$hearing.listener(), level);
		}
	}

	@Inject(method = "isSunBurnTick", at = @At("HEAD"), cancellable = true)
	private void fracturia$resistSun(CallbackInfoReturnable<Boolean> cir) {
		if (Corruption.isCorrupted(this)) {
			cir.setReturnValue(false);
		}
	}
}
