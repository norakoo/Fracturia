package com.norako.fracturia.client.mixin.theme;

import com.norako.fracturia.client.ui.theme.UiThemes;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Le thème d'interface s'applique pendant tout le dessin d'un écran de la partie (infobulles comprises). */
@Mixin(Screen.class)
public abstract class ThemeScreenScopeMixin {
	@Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("HEAD"))
	private void fracturia$beginTheme(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo ci) {
		UiThemes.beginScreen((Screen) (Object) this);
	}

	@Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("RETURN"))
	private void fracturia$endTheme(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo ci) {
		UiThemes.endScreen();
	}
}
