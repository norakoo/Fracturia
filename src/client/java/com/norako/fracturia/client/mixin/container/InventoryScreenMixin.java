package com.norako.fracturia.client.mixin.container;

import com.norako.fracturia.client.screen.inventory.InventoryStyle;
import com.norako.fracturia.client.screen.inventory.SlotHover;
import com.norako.fracturia.client.ui.UiRect;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Inventaire de survie : décor Fracturia ({@link InventoryStyle}) à la place de la texture de
 * Minecraft, personnage sur son socle, titre doré. Les cases et leur fonctionnement ne changent pas.
 */
@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin extends AbstractRecipeBookScreen<InventoryMenu> {
	@Shadow
	private float xMouse;
	@Shadow
	private float yMouse;

	private InventoryScreenMixin(InventoryMenu menu, RecipeBookComponent<?> recipeBook, Inventory inventory, Component title) {
		super(menu, recipeBook, inventory, title);
	}

	@Inject(method = "init", at = @At("HEAD"))
	private void fracturia$resetHover(CallbackInfo ci) {
		SlotHover.reset();
	}

	@Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
	private void fracturia$background(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo ci) {
		InventoryStyle.extractBackground(graphics, this, menu, leftPos, topPos, imageWidth, imageHeight);
		minecraft.gui.hud.extractDeferredSubtitles();
		UiRect window = InventoryStyle.playerWindow(leftPos, topPos);
		InventoryScreen.extractEntityInInventoryFollowsMouse(graphics, window.x(), window.y(), window.right(), window.bottom(), 30, 0.0625f,
			xMouse, yMouse, minecraft.player);
		ci.cancel();
	}

	@ModifyArg(method = "extractLabels", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V"),
		index = 4)
	private int fracturia$labelColor(int color) {
		return InventoryStyle.LABEL_COLOR;
	}
}
