package com.norako.fracturia.client.mixin.screen;

import com.norako.fracturia.client.screen.options.OptionsFrame;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Les noms de langues se centrent sur la largeur de la liste en supposant qu'elle touche le bord
 * gauche de l'écran : on ajoute la position réelle de la liste.
 */
@Mixin(targets = "net.minecraft.client.gui.screens.options.LanguageSelectScreen$LanguageSelectionList$Entry")
public abstract class LanguageEntryMixin {
	@ModifyArg(method = "extractContent", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;centeredText(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)V"), index = 2)
	private int fracturia$centerInList(int x) {
		return x + OptionsFrame.listShift();
	}
}
