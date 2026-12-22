package com.norako.fracturia.client.mixin.toast;

import com.norako.fracturia.client.hud.toast.AdvancementRift;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.multiplayer.ClientAdvancements;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Un progrès accompli n'ouvre plus la notification de Minecraft en haut à droite : il ouvre la
 * fracture d'annonce ({@link AdvancementRift}). Les autres notifications passent normalement.
 */
@Mixin(ClientAdvancements.class)
public abstract class AdvancementAnnounceMixin {
	@Redirect(method = "update", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/components/toasts/ToastManager;addToast(Lnet/minecraft/client/gui/components/toasts/Toast;)V"))
	private void fracturia$announce(ToastManager manager, Toast toast) {
		if (toast instanceof AdvancementToast advancement) {
			AdvancementRift.announce(((AdvancementToastAccessor) advancement).fracturia$advancement());
		} else {
			manager.addToast(toast);
		}
	}
}
