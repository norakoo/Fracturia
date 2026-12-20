package com.norako.fracturia.client.mixin;

import com.norako.fracturia.client.ui.ListPanelStyle;
import com.norako.fracturia.client.ui.background.MenuSky;
import com.norako.fracturia.client.worlds.CreateWorldStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.DirectJoinServerScreen;
import net.minecraft.client.gui.screens.ManageServerScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Décor Fracturia à la place de celui de Minecraft pour les écrans de choix et de création du monde solo et pour la liste des serveurs (avec l'ajout d'un serveur et la connexion rapide). */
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
		} else if (self instanceof ManageServerScreen || self instanceof DirectJoinServerScreen) {
			MenuSky.extract(graphics, self.width, self.height, () -> extractBlurredBackground(graphics));
			Minecraft.getInstance().gui.hud.extractDeferredSubtitles();
			ci.cancel();
		}
	}
}
