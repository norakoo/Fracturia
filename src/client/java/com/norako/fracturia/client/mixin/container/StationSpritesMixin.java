package com.norako.fracturia.client.mixin.container;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.norako.fracturia.client.screen.container.StationSprites;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.CartographyTableScreen;
import net.minecraft.client.gui.screens.inventory.CrafterScreen;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.client.gui.screens.inventory.LoomScreen;
import net.minecraft.client.gui.screens.inventory.StonecutterScreen;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Boutons d'enchantement, cases de recettes et de motifs, poignées d'ascenseur, croix d'erreur
 * et cases bloquées du crafter : version Fracturia ({@link StationSprites}) à la place des
 * sprites beiges de Minecraft.
 */
@Mixin({EnchantmentScreen.class, StonecutterScreen.class, LoomScreen.class, CartographyTableScreen.class, CrafterScreen.class})
public abstract class StationSpritesMixin {
	@Redirect(method = {"extractBackground", "extractButtons", "extractDisabledSlot"}, at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
	private void fracturia$sprite(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite, int x, int y, int width, int height) {
		StationSprites.blit(graphics, sprite, x, y, width, height);
	}
}
