package com.norako.fracturia.client.mixin;

import com.norako.fracturia.client.inventory.InventoryStyle;
import com.norako.fracturia.client.inventory.SlotHover;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Survol doré en fondu ({@link SlotHover}) à la place du carré blanc de Minecraft, sur les écrans habillés. */
@Mixin(AbstractContainerScreen.class)
public abstract class ContainerSlotHighlightMixin {
	@Shadow
	protected @Nullable Slot hoveredSlot;

	@Inject(method = "extractSlotHighlightBack", at = @At("HEAD"), cancellable = true)
	private void fracturia$highlightBack(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		if (InventoryStyle.styles((AbstractContainerScreen<?>) (Object) this)) {
			SlotHover.extractBack(graphics, hoveredSlot);
			ci.cancel();
		}
	}

	@Inject(method = "extractSlotHighlightFront", at = @At("HEAD"), cancellable = true)
	private void fracturia$highlightFront(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		if (InventoryStyle.styles((AbstractContainerScreen<?>) (Object) this)) {
			SlotHover.extractFront(graphics);
			ci.cancel();
		}
	}
}
