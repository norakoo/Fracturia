package com.norako.fracturia.client.mixin.hud;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.norako.fracturia.client.hud.StatusIcons;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.contextualbar.JumpableVehicleBar;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Remplissage doré de la barre de saut des montures. */
@Mixin(JumpableVehicleBar.class)
public abstract class JumpBarMixin {
	@Redirect(method = "extractBackground", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIIIIII)V"))
	private void fracturia$progress(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite, int spriteWidth, int spriteHeight,
		int u, int v, int x, int y, int width, int height) {
		StatusIcons.blitRegion(graphics, pipeline, sprite, spriteWidth, spriteHeight, u, v, x, y, width, height);
	}
}
