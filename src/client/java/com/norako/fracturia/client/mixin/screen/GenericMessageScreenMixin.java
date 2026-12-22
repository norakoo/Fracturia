package com.norako.fracturia.client.mixin.screen;

import com.norako.fracturia.client.ui.StyledScreens;
import com.norako.fracturia.client.ui.background.MenuSky;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Messages d'attente de Minecraft (« Sauvegarde du monde »...) sur le ciel des menus de Fracturia. */
@Mixin(GenericMessageScreen.class)
public abstract class GenericMessageScreenMixin extends Screen {
	protected GenericMessageScreenMixin(Component title) {
		super(title);
	}

	@Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
	private void fracturia$styledBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo ci) {
		if (StyledScreens.isShowing()) {
			MenuSky.extract(graphics, width, height, () -> extractBlurredBackground(graphics));
			ci.cancel();
		}
	}
}
