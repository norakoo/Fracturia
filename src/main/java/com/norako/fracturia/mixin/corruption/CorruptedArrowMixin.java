package com.norako.fracturia.mixin.corruption;

import com.norako.fracturia.corruption.Corruption;
import com.norako.fracturia.corruption.variant.CorruptionAbility;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Flèches obscures : une traînée de Sculk suit les flèches tirées par une créature corrompue. */
@Mixin(AbstractArrow.class)
public abstract class CorruptedArrowMixin {
	@Shadow
	protected abstract boolean isInGround();

	@Inject(method = "tick", at = @At("TAIL"))
	private void fracturia$darkTrail(CallbackInfo ci) {
		AbstractArrow arrow = (AbstractArrow) (Object) this;
		if (!arrow.level().isClientSide() || this.isInGround()) {
			return;
		}
		Entity owner = arrow.getOwner();
		if (!(owner instanceof Mob mob) || !Corruption.hasAbility(mob, CorruptionAbility.DARKNESS)) {
			return;
		}
		Vec3 movement = arrow.getDeltaMovement();
		for (int i = 0; i < 3; i++) {
			double back = i / 3.0;
			arrow.level().addParticle(i == 0 ? ParticleTypes.SCULK_SOUL : ParticleTypes.SMOKE,
				arrow.getX() - movement.x * back, arrow.getY() - movement.y * back, arrow.getZ() - movement.z * back, 0.0, 0.0, 0.0);
		}
	}
}
