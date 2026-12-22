package com.norako.fracturia.client.mixin.screen;

import com.llamalad7.mixinextras.sugar.Local;
import com.norako.fracturia.client.screen.death.RespawnFlash;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Le flash de réapparition ({@link RespawnFlash}) par-dessus le jeu et les écrans. */
@Mixin(Gui.class)
public abstract class GuiFlashMixin {
	@Inject(method = "extractRenderState", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/Hud;extractDeferredSubtitles()V"))
	private void fracturia$respawnFlash(DeltaTracker deltaTracker, boolean shouldRenderLevel, boolean resourcesLoaded, CallbackInfo ci,
		@Local GuiGraphicsExtractor graphics) {
		RespawnFlash.extract(graphics);
	}
}
