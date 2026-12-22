package com.norako.fracturia.client.mixin.container;

import com.norako.fracturia.client.screen.inventory.InventoryStyle;
import net.minecraft.client.gui.screens.inventory.BeaconScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Balise : titres « Pouvoir principal / secondaire » en doré, comme les autres titres. */
@Mixin(BeaconScreen.class)
public abstract class BeaconScreenMixin {
	@ModifyArg(method = "extractLabels", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;centeredText(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)V"),
		index = 4)
	private int fracturia$labelColor(int color) {
		return InventoryStyle.LABEL_COLOR;
	}
}
