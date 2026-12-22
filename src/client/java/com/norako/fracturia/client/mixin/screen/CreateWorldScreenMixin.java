package com.norako.fracturia.client.mixin.screen;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.norako.fracturia.client.ui.StyledScreens;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Pas de trait de séparation de Minecraft au-dessus des boutons : le panneau de Fracturia suffit. */
@Mixin(CreateWorldScreen.class)
public abstract class CreateWorldScreenMixin {
	@Redirect(method = "extractRenderState", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIII)V"))
	private void fracturia$skipFooterSeparator(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier texture, int x, int y, float u, float v,
		int width, int height, int textureWidth, int textureHeight) {
		if (!StyledScreens.isShowing()) {
			graphics.blit(pipeline, texture, x, y, u, v, width, height, textureWidth, textureHeight);
		}
	}
}
