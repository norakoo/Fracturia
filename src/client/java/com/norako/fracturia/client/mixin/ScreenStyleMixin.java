package com.norako.fracturia.client.mixin;

import com.norako.fracturia.client.worlds.WorldSelectStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Décor Fracturia à la place de celui de Minecraft pour l'écran de choix du monde solo. */
@Mixin(Screen.class)
public abstract class ScreenStyleMixin {
	@Shadow
	protected abstract void extractBlurredBackground(GuiGraphicsExtractor graphics);

	@Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
	private void fracturia$styledBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo ci) {
		Screen self = (Screen) (Object) this;
		if (self instanceof SelectWorldScreen) {
			WorldSelectStyle.extractBackground(self, graphics, () -> extractBlurredBackground(graphics));
			Minecraft.getInstance().gui.hud.extractDeferredSubtitles();
			ci.cancel();
		}
	}
}
