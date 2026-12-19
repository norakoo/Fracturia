package com.norako.fracturia.client.mixin;

import com.norako.fracturia.client.options.OptionsFrame;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Dans le menu Options, les listes de Minecraft ne dessinent ni leur fond ni leurs traits de
 * séparation : c'est le panneau de Fracturia qui sert de fond.
 */
@Mixin(AbstractSelectionList.class)
public abstract class SelectionListFrameMixin {
	@Inject(method = "extractListBackground", at = @At("HEAD"), cancellable = true)
	private void fracturia$skipListBackground(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		if (OptionsFrame.ownsList((AbstractSelectionList<?>) (Object) this)) {
			ci.cancel();
		}
	}

	@Inject(method = "extractListSeparators", at = @At("HEAD"), cancellable = true)
	private void fracturia$skipListSeparators(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		if (OptionsFrame.ownsList((AbstractSelectionList<?>) (Object) this)) {
			ci.cancel();
		}
	}
}
