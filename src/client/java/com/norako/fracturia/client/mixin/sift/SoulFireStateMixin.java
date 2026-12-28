package com.norako.fracturia.client.mixin.sift;

import com.norako.fracturia.client.dimension.sift.soul.SoulFire;
import com.norako.fracturia.dimension.sift.soul.Soulsickness;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Celui qui a la Soulsickness est en flammes, même s'il ne brûle pas pour de vrai. */
@Mixin(EntityRenderer.class)
public abstract class SoulFireStateMixin<T extends Entity, S extends EntityRenderState> {
	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void fracturia$soulFire(T entity, S state, float partialTicks, CallbackInfo ci) {
		boolean burning = Soulsickness.isBurning(entity);
		state.setData(SoulFire.BURNING, burning);
		state.displayFireAnimation |= burning && !entity.isSpectator();
	}
}
