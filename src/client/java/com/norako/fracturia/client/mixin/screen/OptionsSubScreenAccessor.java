package com.norako.fracturia.client.mixin.screen;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Donne accès à l'écran précédent d'un écran de réglages, pour savoir s'il fait partie du menu Options. */
@Mixin(OptionsSubScreen.class)
public interface OptionsSubScreenAccessor {
	@Accessor("lastScreen")
	Screen fracturia$getLastScreen();
}
