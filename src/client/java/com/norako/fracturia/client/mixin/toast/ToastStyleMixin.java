package com.norako.fracturia.client.mixin.toast;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.norako.fracturia.client.hud.toast.HudToasts;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.RecipeToast;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.components.toasts.TutorialToast;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Fond Fracturia des notifications système, recette et tutoriel ({@link HudToasts}). Pas les progrès. */
@Mixin({SystemToast.class, RecipeToast.class, TutorialToast.class})
public abstract class ToastStyleMixin {
	@Redirect(method = "extractRenderState", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
	private void fracturia$background(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite, int x, int y, int width, int height) {
		HudToasts.blit(graphics, sprite, x, y, width, height);
	}
}
