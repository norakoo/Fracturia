package com.norako.fracturia.client.mixin.screen;

import com.norako.fracturia.client.screen.options.OptionsFrame;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Les titres de catégories de touches se centrent sur la largeur de la liste en supposant qu'elle
 * touche le bord gauche de l'écran : on ajoute la position réelle de la liste.
 */
@Mixin(targets = "net.minecraft.client.gui.screens.options.controls.KeyBindsList$CategoryEntry")
public abstract class KeyBindsCategoryEntryMixin {
	@ModifyArg(method = "extractContent", at = @At(value = "INVOKE", target = "setPosition(II)V"), index = 0)
	private int fracturia$centerInList(int x) {
		return x + OptionsFrame.listShift();
	}
}
