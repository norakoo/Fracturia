package com.norako.fracturia.client.mixin.toast;

import com.norako.fracturia.client.hud.toast.HudToasts;
import net.minecraft.client.gui.components.toasts.SystemToast;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Titre doré des notifications système ({@link HudToasts#textColor}). */
@Mixin(SystemToast.class)
public abstract class SystemToastMixin {
	@ModifyArg(method = "extractTextLines", index = 4, at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)V"))
	private int fracturia$color(int color) {
		return HudToasts.textColor(color);
	}
}
