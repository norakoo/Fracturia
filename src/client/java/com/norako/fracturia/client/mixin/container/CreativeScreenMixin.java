package com.norako.fracturia.client.mixin.container;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.norako.fracturia.client.screen.creative.CreativeStyle;
import com.norako.fracturia.client.screen.creative.CreativeTabStyle;
import com.norako.fracturia.client.screen.inventory.SlotHover;
import net.fabricmc.fabric.api.client.creativetab.v1.FabricCreativeModeInventoryScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mode créatif au style Fracturia ({@link CreativeStyle}, {@link CreativeTabStyle}) : panneau,
 * cases, recherche, ascenseur et onglets redessinés, titre doré. Seul le dessin change.
 */
@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeScreenMixin extends AbstractContainerScreen<CreativeModeInventoryScreen.ItemPickerMenu> {
	@Shadow
	private static CreativeModeTab selectedTab;
	@Shadow
	private @Nullable Slot destroyItemSlot;
	@Shadow
	private boolean scrolling;
	@Shadow
	private EditBox searchBox;

	private CreativeScreenMixin(CreativeModeInventoryScreen.ItemPickerMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
	}

	@Shadow
	protected abstract boolean canScroll();

	@Inject(method = "init", at = @At("HEAD"))
	private void fracturia$resetHover(CallbackInfo ci) {
		SlotHover.reset();
	}

	@Inject(method = "extractBackground", at = @At("HEAD"))
	private void fracturia$beginTabs(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo ci) {
		CreativeTabStyle.beginFrame();
	}

	/** Le panneau Fracturia à la place de la texture de l'onglet. */
	@Redirect(method = "extractBackground", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIII)V"))
	private void fracturia$panel(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier texture, int x, int y, float u, float v,
		int width, int height, int textureWidth, int textureHeight) {
		CreativeStyle.extractPanel(graphics, menu, selectedTab, destroyItemSlot, searchBox.isFocused(), leftPos, topPos, imageWidth, imageHeight);
	}

	/** La poignée de l'ascenseur. */
	@Redirect(method = "extractBackground", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
	private void fracturia$scroller(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite, int x, int y, int width, int height) {
		CreativeStyle.extractScroller(graphics, x, y, canScroll(), scrolling);
	}

	/** Les onglets façon Firmament (les onglets des autres pages de Fabric restent cachés). */
	@Inject(method = "extractTabButton", at = @At("HEAD"), cancellable = true)
	private void fracturia$tab(GuiGraphicsExtractor graphics, int mouseX, int mouseY, CreativeModeTab tab, CallbackInfo ci) {
		ci.cancel();
		FabricCreativeModeInventoryScreen pages = (FabricCreativeModeInventoryScreen) this;
		if (!pages.getTabsOnPage(pages.getCurrentPage()).contains(tab)) {
			return;
		}
		boolean top = tab.row() == CreativeModeTab.Row.TOP;
		int x = leftPos + tabX(tab);
		int areaY = top ? topPos - 32 : topPos + imageHeight;
		boolean hovered = mouseX >= x && mouseX < x + 26 && mouseY >= areaY && mouseY < areaY + 32;
		CreativeTabStyle.extract(graphics, tab, x, top ? topPos : topPos + imageHeight, top, tab == selectedTab, hovered);
	}

	@ModifyArg(method = "extractLabels", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V"),
		index = 4)
	private int fracturia$labelColor(int color) {
		return CreativeStyle.LABEL_COLOR;
	}

	/** Même calcul que Minecraft (getTabX, privée). */
	private int tabX(CreativeModeTab tab) {
		int column = tab.column();
		return tab.isAlignedRight() ? imageWidth - 27 * (7 - column) + 1 : 27 * column;
	}
}
