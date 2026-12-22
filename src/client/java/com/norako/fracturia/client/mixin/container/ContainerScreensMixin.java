package com.norako.fracturia.client.mixin.container;

import com.norako.fracturia.client.screen.container.ContainerStyle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractFurnaceScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.inventory.DispenserScreen;
import net.minecraft.client.gui.screens.inventory.GrindstoneScreen;
import net.minecraft.client.gui.screens.inventory.HopperScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Coffres, Shulker, entonnoir, distributeur/dropper, établi, fours et meule : décor Fracturia
 * ({@link ContainerStyle}) à la place de la texture de Minecraft. Les cases ne bougent pas.
 */
@Mixin({AbstractFurnaceScreen.class, ContainerScreen.class, ShulkerBoxScreen.class, HopperScreen.class, DispenserScreen.class, CraftingScreen.class,
	GrindstoneScreen.class})
public abstract class ContainerScreensMixin extends AbstractContainerScreen<AbstractContainerMenu> {
	private ContainerScreensMixin(AbstractContainerMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
	}

	@Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
	private void fracturia$background(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo ci) {
		ContainerStyle.extractBackground(graphics, this, menu, leftPos, topPos, imageWidth, imageHeight);
		minecraft.gui.hud.extractDeferredSubtitles();
		ci.cancel();
	}
}
