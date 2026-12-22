package com.norako.fracturia.client.mixin.screen;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.multiplayer.ClientAdvancements;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Lit les données de l'écran vanilla des avancements pour les passer à l'écran Fracturia.
 */
@Mixin(AdvancementsScreen.class)
public interface AdvancementsScreenAccessor {
	@Accessor("advancements")
	ClientAdvancements fracturia$getAdvancements();

	@Accessor("lastScreen")
	Screen fracturia$getLastScreen();
}
