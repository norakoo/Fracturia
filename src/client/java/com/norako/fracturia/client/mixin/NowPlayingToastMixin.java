package com.norako.fracturia.client.mixin;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.NowPlayingToast;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.injection.Redirect;
import com.norako.fracturia.client.hud.HudToasts;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Fond Fracturia de la notification « Musique en cours » ({@link HudToasts}). */
@Mixin(NowPlayingToast.class)
public abstract class NowPlayingToastMixin {
	@Redirect(method = "extractToast", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
	private static void fracturia$background(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite, int x, int y, int width, int height) {
		HudToasts.blit(graphics, sprite, x, y, width, height);
	}
}
