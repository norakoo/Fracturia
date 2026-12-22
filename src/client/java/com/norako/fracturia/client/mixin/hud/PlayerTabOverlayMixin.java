package com.norako.fracturia.client.mixin.hud;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.norako.fracturia.client.hud.HudTexts;
import com.norako.fracturia.client.hud.StatusIcons;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Liste des joueurs (touche Tab) : panneaux Fracturia et cœurs de cristal. */
@Mixin(PlayerTabOverlay.class)
public abstract class PlayerTabOverlayMixin {
	@Redirect(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"))
	private void fracturia$tabFill(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1, int color) {
		HudTexts.tabFill(graphics, x0, y0, x1, y1, color);
	}

	@Redirect(method = "extractTablistHearts", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
	private void fracturia$tabHeart(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite, int x, int y, int width, int height) {
		StatusIcons.blit(graphics, pipeline, sprite, x, y, width, height);
	}
}
