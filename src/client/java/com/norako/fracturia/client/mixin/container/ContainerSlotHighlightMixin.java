package com.norako.fracturia.client.mixin.container;

import com.norako.fracturia.client.screen.inventory.InventoryStyle;
import com.norako.fracturia.client.screen.inventory.SlotHover;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Sur les écrans habillés ({@link InventoryStyle#styles}) : survol doré en fondu ({@link SlotHover})
 * à la place du carré blanc de Minecraft, et titres dorés.
 */
@Mixin(AbstractContainerScreen.class)
public abstract class ContainerSlotHighlightMixin {
	@Shadow
	protected @Nullable Slot hoveredSlot;

	@Inject(method = "init", at = @At("HEAD"))
	private void fracturia$resetHover(CallbackInfo ci) {
		if (InventoryStyle.styles((AbstractContainerScreen<?>) (Object) this)) {
			SlotHover.reset();
		}
	}

	@ModifyArg(method = "extractLabels", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V"),
		index = 4)
	private int fracturia$labelColor(int color) {
		return InventoryStyle.styles((AbstractContainerScreen<?>) (Object) this) ? InventoryStyle.LABEL_COLOR : color;
	}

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
