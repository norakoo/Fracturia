package com.norako.fracturia.mixin;

import com.norako.fracturia.corruption.CorruptedHearing;
import com.norako.fracturia.corruption.Corruption;
import com.norako.fracturia.corruption.CorruptionAbility;
import java.util.function.BiConsumer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.DynamicGameEventListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Comportement des créatures corrompues : ouïe, âmes de Sculk qui s'échappent, pas de brûlure au soleil. */
@Mixin(Mob.class)
public abstract class CorruptedMobMixin extends LivingEntity {
	/** Une âme toutes les 15 ticks en moyenne. */
	@Unique
	private static final int FRACTURIA$SOUL_INTERVAL = 15;

	@Unique
	private CorruptedHearing fracturia$hearing;

	protected CorruptedMobMixin(EntityType<? extends LivingEntity> type, Level level) {
		super(type, level);
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void fracturia$tickCorruption(CallbackInfo ci) {
		if (!this.isAlive() || !Corruption.isCorrupted(this)) {
			return;
		}
		if (this.level() instanceof ServerLevel level) {
			if (fracturia$hearing == null && Corruption.hasAbility((Mob) (Object) this, CorruptionAbility.HEARING)) {
				fracturia$hearing = new CorruptedHearing((Mob) (Object) this);
				fracturia$hearing.listener().add(level);
			}
			if (fracturia$hearing != null) {
				fracturia$hearing.tick(level);
			}
		} else if (!this.isInvisible() && this.getRandom().nextInt(FRACTURIA$SOUL_INTERVAL) == 0) {
			this.level().addParticle(ParticleTypes.SCULK_SOUL,
				this.getRandomX(0.6), this.getRandomY(), this.getRandomZ(0.6), 0.0, 0.03, 0.0);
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
