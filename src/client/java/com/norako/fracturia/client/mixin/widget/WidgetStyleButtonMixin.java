package com.norako.fracturia.client.mixin.widget;

import com.norako.fracturia.client.ui.UiAnimation;
import com.norako.fracturia.client.ui.widget.WidgetStyle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Cadre des boutons de Minecraft (boutons simples et boutons à choix) au style Fracturia, avec un
 * survol animé, sur les écrans où {@link WidgetStyle#enabled()} est vrai.
 */
@Mixin(AbstractButton.class)
public abstract class WidgetStyleButtonMixin {
	@Unique
	private final UiAnimation.FrameClock fracturia$clock = new UiAnimation.FrameClock();
	@Unique
	private float fracturia$hover;

	@Inject(method = "extractDefaultSprite", at = @At("HEAD"), cancellable = true)
	private void fracturia$styledSprite(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		if (!WidgetStyle.enabled()) {
			return;
		}
		AbstractWidget self = (AbstractWidget) (Object) this;
		fracturia$hover = UiAnimation.approach(fracturia$hover, self.isHoveredOrFocused() ? 1.0f : 0.0f, 16.0f, fracturia$clock.tick());
		WidgetStyle.button(graphics, self.getX(), self.getY(), self.getWidth(), self.getHeight(), fracturia$hover, self.active, ((AbstractWidgetAccessor) self).fracturia$getAlpha());
		ci.cancel();
	}
}
