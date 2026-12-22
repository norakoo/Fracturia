package com.norako.fracturia.client.mixin.container;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.norako.fracturia.client.screen.container.StationSprites;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Boutons d'effets et de validation de la balise : cases Fracturia ({@link StationSprites}). */
@Mixin(targets = "net.minecraft.client.gui.screens.inventory.BeaconScreen$BeaconScreenButton")
public abstract class BeaconButtonMixin {
	@Redirect(method = "extractContents", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
	private void fracturia$button(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite, int x, int y, int width, int height) {
		StationSprites.blit(graphics, sprite, x, y, width, height);
	}
}
