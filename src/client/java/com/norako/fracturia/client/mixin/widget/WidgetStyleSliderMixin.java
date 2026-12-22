package com.norako.fracturia.client.mixin.widget;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.norako.fracturia.client.ui.UiAnimation;
import com.norako.fracturia.client.ui.widget.WidgetStyle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Curseurs de Minecraft au style Fracturia (cadre, partie remplie, poignée fine) sur les écrans
 * où {@link WidgetStyle#enabled()} est vrai. Le texte et le comportement ne changent pas.
 */
@Mixin(AbstractSliderButton.class)
public abstract class WidgetStyleSliderMixin {
	@Shadow
	protected double value;
	@Shadow
	protected boolean canChangeValue;
	@Shadow
	private boolean dragging;

	@Unique
	private final UiAnimation.FrameClock fracturia$clock = new UiAnimation.FrameClock();
	@Unique
	private float fracturia$hover;

	/** Le cadre du curseur : remplacé par tout l'habillage Fracturia. */
	@Redirect(method = "extractWidgetRenderState", at = @At(value = "INVOKE", ordinal = 0,
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIII)V"))
	private void fracturia$styledTrack(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite, int x, int y, int width, int height, int color) {
		if (!WidgetStyle.enabled()) {
			graphics.blitSprite(pipeline, sprite, x, y, width, height, color);
			return;
		}
		AbstractWidget self = (AbstractWidget) (Object) this;
		boolean lit = self.isHovered() || canChangeValue || dragging;
		fracturia$hover = UiAnimation.approach(fracturia$hover, lit ? 1.0f : 0.0f, 16.0f, fracturia$clock.tick());
		WidgetStyle.slider(graphics, x, y, width, height, value, fracturia$hover, self.active, dragging || canChangeValue,
			((AbstractWidgetAccessor) self).fracturia$getAlpha());
	}

	/** La poignée de Minecraft : déjà dessinée par l'habillage. */
	@Redirect(method = "extractWidgetRenderState", at = @At(value = "INVOKE", ordinal = 1,
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIII)V"))
	private void fracturia$styledHandle(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite, int x, int y, int width, int height, int color) {
		if (!WidgetStyle.enabled()) {
			graphics.blitSprite(pipeline, sprite, x, y, width, height, color);
		}
	}
}
