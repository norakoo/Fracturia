package com.norako.fracturia.client.mixin.screen;

import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Mise en page de l'écran de création de monde (hauteur des onglets et du pied), pour son décor. */
@Mixin(CreateWorldScreen.class)
public interface CreateWorldScreenAccessor {
	@Accessor("layout")
	HeaderAndFooterLayout fracturia$getLayout();
}
