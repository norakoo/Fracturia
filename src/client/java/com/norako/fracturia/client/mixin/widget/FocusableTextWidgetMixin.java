package com.norako.fracturia.client.mixin.widget;

import com.norako.fracturia.client.ui.StyledScreens;
import com.norako.fracturia.client.ui.UiRect;
import com.norako.fracturia.client.ui.UiSprites;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.FocusableTextWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Cadres de texte de Minecraft (« Sauvegarde du monde »...) : sur les écrans habillés, un panneau de
 * Fracturia à la place du fond noir et du contour blanc.
 */
@Mixin(FocusableTextWidget.class)
public abstract class FocusableTextWidgetMixin {
	@Redirect(method = "extractWidgetRenderState", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"))
	private void fracturia$panelBackground(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1, int color) {
		if (StyledScreens.isShowing()) {
			UiSprites.draw(graphics, UiSprites.PANEL, new UiRect(x0 - 1, y0, x1 - x0 + 1, y1 - y0));
		} else {
			graphics.fill(x0, y0, x1, y1, color);
		}
	}

	@Redirect(method = "extractWidgetRenderState", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;outline(IIIII)V"))
	private void fracturia$skipOutline(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int color) {
		if (!StyledScreens.isShowing()) {
			graphics.outline(x, y, width, height, color);
		}
	}
}
