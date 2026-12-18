package com.norako.fracturia.client.mixin;

import com.norako.fracturia.client.advancement.FracturiaAdvancementsScreen;
import com.norako.fracturia.client.title.FracturiaTitleScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Remplace des écrans de Minecraft par ceux de Fracturia, quelle que soit la façon de les ouvrir :
 * le menu des avancements (touche, menu pause...) et le menu principal (hors version démo).
 */
@Mixin(Gui.class)
public abstract class GuiSetScreenMixin {
	@ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
	private Screen fracturia$replaceAdvancementsScreen(Screen screen) {
		if (screen != null && screen.getClass() == AdvancementsScreen.class) {
			AdvancementsScreenAccessor vanilla = (AdvancementsScreenAccessor) screen;
			return new FracturiaAdvancementsScreen(vanilla.fracturia$getAdvancements(), vanilla.fracturia$getLastScreen());
		}
		if (screen != null && screen.getClass() == TitleScreen.class && !Minecraft.getInstance().isDemo()) {
			// Fondu depuis le noir seulement au lancement du jeu (aucun écran avant).
			return new FracturiaTitleScreen(((Gui) (Object) this).screen() == null);
		}
		return screen;
	}
}
