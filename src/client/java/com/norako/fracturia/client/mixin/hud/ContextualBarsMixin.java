package com.norako.fracturia.client.mixin.hud;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.norako.fracturia.client.hud.StatusIcons;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.contextualbar.JumpableVehicleBar;
import net.minecraft.client.gui.contextualbar.LocatorBar;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Barre de saut des montures et barre de localisation (multijoueur) : rails Fracturia ({@link StatusIcons}). */
@Mixin({JumpableVehicleBar.class, LocatorBar.class})
public abstract class ContextualBarsMixin {
	@Redirect(method = "extractBackground", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
	private void fracturia$bar(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite, int x, int y, int width, int height) {
		StatusIcons.blit(graphics, pipeline, sprite, x, y, width, height);
	}
}
