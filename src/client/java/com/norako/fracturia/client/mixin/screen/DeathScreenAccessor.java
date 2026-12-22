package com.norako.fracturia.client.mixin.screen;

import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Ce que l'écran de mort de Minecraft sait de la mort, pour le passer à celui de Fracturia. */
@Mixin(DeathScreen.class)
public interface DeathScreenAccessor {
	@Accessor("causeOfDeath")
	Component fracturia$getCauseOfDeath();

	@Accessor("hardcore")
	boolean fracturia$isHardcore();

	@Accessor("player")
	LocalPlayer fracturia$getPlayer();
}
