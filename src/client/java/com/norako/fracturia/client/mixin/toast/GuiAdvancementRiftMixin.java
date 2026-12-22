package com.norako.fracturia.client.mixin.toast;

import com.llamalad7.mixinextras.sugar.Local;
import com.norako.fracturia.client.hud.toast.AdvancementRift;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** La fracture d'annonce des progrès, dessinée juste avant les notifications (par-dessus jeu et écrans). */
@Mixin(Gui.class)
public abstract class GuiAdvancementRiftMixin {
	@Inject(method = "extractRenderState", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/components/toasts/ToastManager;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"))
	private void fracturia$advancementRift(DeltaTracker deltaTracker, boolean shouldRenderLevel, boolean resourcesLoaded, CallbackInfo ci,
		@Local GuiGraphicsExtractor graphics) {
		AdvancementRift.extract(graphics);
	}
}
