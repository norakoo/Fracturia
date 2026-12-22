package com.norako.fracturia.client.mixin.screen;

import com.norako.fracturia.client.screen.options.OptionsFrame;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Les lignes des listes de réglages de Minecraft se placent au centre de l'écran. Dans le menu
 * Options de Fracturia, elles se placent au centre du panneau de contenu.
 */
@Mixin(targets = {"net.minecraft.client.gui.components.OptionsList$Entry", "net.minecraft.client.gui.components.OptionsList$HeaderEntry"})
public abstract class OptionsListEntryMixin {
	@ModifyArg(method = "extractContent", at = @At(value = "INVOKE", target = "setPosition(II)V"), index = 0)
	private int fracturia$centerInPanel(int x) {
		return x + OptionsFrame.contentShift();
	}
}
