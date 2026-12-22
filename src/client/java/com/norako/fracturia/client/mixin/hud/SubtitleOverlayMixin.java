package com.norako.fracturia.client.mixin.hud;

import com.norako.fracturia.client.hud.HudTexts;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.SubtitleOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Sous-titres sonores (en bas à droite) dans des cartouches d'infobulle Fracturia. */
@Mixin(SubtitleOverlay.class)
public abstract class SubtitleOverlayMixin {
	@Redirect(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"))
	private void fracturia$subtitleBack(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1, int color) {
		HudTexts.subtitleBack(graphics, x0, y0, x1, y1, color);
	}
}
