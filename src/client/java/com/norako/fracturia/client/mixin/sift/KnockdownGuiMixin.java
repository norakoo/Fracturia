package com.norako.fracturia.client.mixin.sift;

import com.llamalad7.mixinextras.sugar.Local;
import com.norako.fracturia.client.dimension.sift.knockdown.KnockdownHud;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Les notifications, les progrès et les sous-titres font aussi partie de l'interface d'un joueur assommé. */
@Mixin(Gui.class)
abstract class KnockdownGuiMixin {
	@Inject(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Hud;extractDeferredSubtitles()V", shift = At.Shift.AFTER))
	private void fracturia$endDazed(DeltaTracker deltaTracker, boolean shouldRenderLevel, boolean resourcesLoaded, CallbackInfo info, @Local GuiGraphicsExtractor graphics) {
		KnockdownHud.end(graphics, deltaTracker.getGameTimeDeltaPartialTick(false));
	}
}
