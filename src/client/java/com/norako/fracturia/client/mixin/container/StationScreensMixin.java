package com.norako.fracturia.client.mixin.container;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.norako.fracturia.client.screen.container.ContainerStyle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.BeaconScreen;
import net.minecraft.client.gui.screens.inventory.BrewingStandScreen;
import net.minecraft.client.gui.screens.inventory.CartographyTableScreen;
import net.minecraft.client.gui.screens.inventory.CrafterScreen;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.client.gui.screens.inventory.LoomScreen;
import net.minecraft.client.gui.screens.inventory.StonecutterScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Stations « à mécanisme » (enchantement, alambic, balise, tailleur, métier, cartographie,
 * crafter) : seule la grande image de fond de Minecraft est remplacée par le décor Fracturia
 * ({@link ContainerStyle}). Tout ce que Minecraft dessine ensuite (livre, bulles, boutons,
 * motifs, carte, paiements…) reste à sa place, par-dessus.
 */
@Mixin({EnchantmentScreen.class, BrewingStandScreen.class, BeaconScreen.class, StonecutterScreen.class, LoomScreen.class,
	CartographyTableScreen.class, CrafterScreen.class})
public abstract class StationScreensMixin extends AbstractContainerScreen<AbstractContainerMenu> {
	private StationScreensMixin(AbstractContainerMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
	}

	@Redirect(method = "extractBackground", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIII)V"))
	private void fracturia$background(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier texture, int x, int y,
		float u, float v, int width, int height, int textureWidth, int textureHeight) {
		ContainerStyle.extractBackground(graphics, this, menu, x, y, width, height);
	}
}
