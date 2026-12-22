package com.norako.fracturia.client.mixin.container;

import com.norako.fracturia.client.screen.container.ContainerStyle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ItemCombinerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ItemCombinerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Enclume et table de forgeron : décor Fracturia ({@link ContainerStyle}) à la place de la
 * texture de Minecraft. La croix d'erreur, les silhouettes des cases vides et le mannequin de
 * la table de forgeron restent dessinés par Minecraft, par-dessus.
 */
@Mixin(ItemCombinerScreen.class)
public abstract class ItemCombinerScreenMixin extends AbstractContainerScreen<ItemCombinerMenu> {
	private ItemCombinerScreenMixin(ItemCombinerMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
	}

	@Shadow
	protected abstract void extractErrorIcon(GuiGraphicsExtractor graphics, int xo, int yo);

	@Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
	private void fracturia$background(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo ci) {
		ContainerStyle.extractBackground(graphics, this, menu, leftPos, topPos, imageWidth, imageHeight);
		minecraft.gui.hud.extractDeferredSubtitles();
		extractErrorIcon(graphics, leftPos, topPos);
		ci.cancel();
	}
}
