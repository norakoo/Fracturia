package com.norako.fracturia.client.mixin;

import net.minecraft.client.gui.components.toasts.RecipeToast;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import com.norako.fracturia.client.hud.HudToasts;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Textes de la notification « Nouvelles recettes » lisibles sur le fond sombre ({@link HudToasts#textColor}). */
@Mixin(RecipeToast.class)
public abstract class RecipeToastMixin {
	@ModifyArg(method = "extractRenderState", index = 4, at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V"))
	private int fracturia$color(int color) {
		return HudToasts.textColor(color);
	}
}
