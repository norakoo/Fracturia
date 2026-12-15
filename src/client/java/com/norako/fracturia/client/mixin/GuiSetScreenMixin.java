package com.norako.fracturia.client.mixin;

import com.norako.fracturia.client.advancement.FracturiaAdvancementsScreen;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Remplace l'écran vanilla des avancements par celui de Fracturia, quelle que soit la façon
 * de l'ouvrir (touche des avancements, menu pause...).
 */
@Mixin(Gui.class)
public abstract class GuiSetScreenMixin {
	@ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
	private Screen fracturia$replaceAdvancementsScreen(Screen screen) {
		if (screen != null && screen.getClass() == AdvancementsScreen.class) {
			AdvancementsScreenAccessor vanilla = (AdvancementsScreenAccessor) screen;
			return new FracturiaAdvancementsScreen(vanilla.fracturia$getAdvancements(), vanilla.fracturia$getLastScreen());
		}
		return screen;
	}
}
