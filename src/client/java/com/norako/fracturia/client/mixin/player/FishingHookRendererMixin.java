package com.norako.fracturia.client.mixin.player;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.norako.fracturia.client.entity.player.RodTip;
import net.minecraft.client.renderer.entity.FishingHookRenderer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** La ligne reste accrochée au bout de la canne pendant nos gestes. */
@Mixin(FishingHookRenderer.class)
abstract class FishingHookRendererMixin {
	@ModifyReturnValue(method = "getPlayerHandPos", at = @At("RETURN"))
	private Vec3 fracturia$followRod(Vec3 usual, Player owner, float swing, float partialTicks) {
		Vec3 tip = RodTip.of(owner, partialTicks);
		return tip == null ? usual : tip;
	}
}
