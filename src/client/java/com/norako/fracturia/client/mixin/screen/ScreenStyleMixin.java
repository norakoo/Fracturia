package com.norako.fracturia.client.mixin.screen;

import com.norako.fracturia.client.screen.world.CreateWorldStyle;
import com.norako.fracturia.client.ui.StyledScreens;
import com.norako.fracturia.client.ui.background.MenuSky;
import com.norako.fracturia.client.ui.widget.ListPanelStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Décor Fracturia à la place de celui de Minecraft pour les écrans de choix et de création du monde solo et pour la liste des serveurs, le voile violet derrière le mode créatif, et le ciel seul pour les écrans simples (voir StyledScreens.isSkyOnly). */
@Mixin(Screen.class)
public abstract class ScreenStyleMixin {
	@Shadow
	protected abstract void extractBlurredBackground(GuiGraphicsExtractor graphics);

	@Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
	private void fracturia$styledBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo ci) {
		Screen self = (Screen) (Object) this;
		if (self instanceof SelectWorldScreen || self instanceof JoinMultiplayerScreen) {
			ListPanelStyle.extractBackground(self, graphics, () -> extractBlurredBackground(graphics));
			Minecraft.getInstance().gui.hud.extractDeferredSubtitles();
			ci.cancel();
		} else if (self instanceof CreateWorldScreen create) {
			CreateWorldStyle.extractBackground(create, graphics, () -> extractBlurredBackground(graphics));
			Minecraft.getInstance().gui.hud.extractDeferredSubtitles();
			ci.cancel();
		} else if (self instanceof CreativeModeInventoryScreen) {
			MenuSky.extractVeil(graphics, self.width, self.height);
			Minecraft.getInstance().gui.hud.extractDeferredSubtitles();
			ci.cancel();
		} else if (StyledScreens.isSkyOnly(self)) {
			MenuSky.extract(graphics, self.width, self.height, () -> extractBlurredBackground(graphics));
			Minecraft.getInstance().gui.hud.extractDeferredSubtitles();
			ci.cancel();
		}
	}
}
