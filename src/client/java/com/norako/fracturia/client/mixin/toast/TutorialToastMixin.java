package com.norako.fracturia.client.mixin.toast;

import com.norako.fracturia.client.hud.toast.HudToasts;
import net.minecraft.client.gui.components.toasts.TutorialToast;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Textes et barre de progression du tutoriel aux couleurs Fracturia ({@link HudToasts}). */
@Mixin(TutorialToast.class)
public abstract class TutorialToastMixin {
	@ModifyArg(method = "extractRenderState", index = 4, at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)V"))
	private int fracturia$color(int color) {
		return HudToasts.textColor(color);
	}

	/** Le titre reçoit sa couleur (violet foncé) dès la construction de la notification. */
	@ModifyArg(method = "<init>(Lnet/minecraft/client/gui/Font;Lnet/minecraft/client/gui/components/toasts/TutorialToast$Icons;Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/Component;ZI)V",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/MutableComponent;withColor(I)Lnet/minecraft/network/chat/MutableComponent;"))
	private int fracturia$titleColor(int color) {
		return HudToasts.textColor(color);
	}

	@ModifyArg(method = "extractRenderState", index = 4, at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"))
	private int fracturia$progress(int color) {
		return HudToasts.progressColor(color);
	}
}
