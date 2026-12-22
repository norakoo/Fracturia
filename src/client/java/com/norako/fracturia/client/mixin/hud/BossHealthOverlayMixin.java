package com.norako.fracturia.client.mixin.hud;

import com.norako.fracturia.client.hud.bossbar.HdBossBarOverlay;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.BossHealthOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Prend en charge l'affichage des barres de boss quand au moins une barre HD de Fracturia est à l'écran.
 * Sinon, Minecraft dessine ses barres normalement.
 */
@Mixin(BossHealthOverlay.class)
public abstract class BossHealthOverlayMixin {
	@Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
	private void fracturia$extractHdBars(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		if (HdBossBarOverlay.extract((BossHealthOverlayAccessor) this, graphics)) {
			ci.cancel();
		}
	}
}
