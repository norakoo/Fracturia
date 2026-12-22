package com.norako.fracturia.client.mixin.hud;

import com.norako.fracturia.client.hud.HudTexts;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Fond des lignes du chat teinté de violet ({@link HudTexts#chatBackground}). Les lignes sont
 * dessinées dans une lambda ({@code lambda$extractRenderState$1}), le reste dans la version privée
 * de {@code extractRenderState} qui reçoit un {@code ChatGraphicsAccess}.
 */
@Mixin(ChatComponent.class)
public abstract class ChatBackgroundMixin {
	private static final String BLACK = "Lnet/minecraft/util/ARGB;black(F)I";

	@Redirect(method = "lambda$extractRenderState$1", at = @At(value = "INVOKE", target = BLACK))
	private static int fracturia$lineBackground(float alpha) {
		return HudTexts.chatBackground(alpha);
	}

	@Redirect(method = "extractRenderState(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;)V", at = @At(value = "INVOKE", target = BLACK))
	private int fracturia$otherBackground(float alpha) {
		return HudTexts.chatBackground(alpha);
	}
}
