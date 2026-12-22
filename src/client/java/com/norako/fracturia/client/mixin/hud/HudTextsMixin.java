package com.norako.fracturia.client.mixin.hud;

import com.norako.fracturia.client.hud.HeldItemName;
import com.norako.fracturia.client.hud.HudTexts;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * HUD Fracturia, textes : barre d'action dans un cartouche, titres soulignés d'or
 * ({@link HudTexts}), tableau des scores dans un panneau.
 */
@Mixin(Hud.class)
public abstract class HudTextsMixin {
	private static final String TEXT_WITH_BACKDROP =
		"Lnet/minecraft/client/gui/GuiGraphicsExtractor;textWithBackdrop(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIII)V";
	private static final String FILL = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V";

	@Redirect(method = "extractOverlayMessage", at = @At(value = "INVOKE", target = TEXT_WITH_BACKDROP))
	private void fracturia$actionBar(GuiGraphicsExtractor graphics, Font font, Component text, int x, int y, int width, int color) {
		HeldItemName.extract(graphics, font, text, x, y, width, color);
	}

	@Redirect(method = "extractTitle", at = @At(value = "INVOKE", target = TEXT_WITH_BACKDROP, ordinal = 0))
	private void fracturia$title(GuiGraphicsExtractor graphics, Font font, Component text, int x, int y, int width, int color) {
		HudTexts.title(graphics, font, text, x, y, width, color);
	}

	@Redirect(method = "extractTitle", at = @At(value = "INVOKE", target = TEXT_WITH_BACKDROP, ordinal = 1))
	private void fracturia$subtitle(GuiGraphicsExtractor graphics, Font font, Component text, int x, int y, int width, int color) {
		HudTexts.subtitle(graphics, font, text, x, y, width, color);
	}

	@Redirect(method = "displayScoreboardSidebar", at = @At(value = "INVOKE", target = FILL, ordinal = 0))
	private void fracturia$scoreboardHeader(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1, int color) {
		HudTexts.scoreboardHeader(y0);
	}

	@Redirect(method = "displayScoreboardSidebar", at = @At(value = "INVOKE", target = FILL, ordinal = 1))
	private void fracturia$scoreboardBody(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1, int color) {
		HudTexts.scoreboardBody(graphics, x0, y0, x1, y1);
	}

	@ModifyArg(method = "displayScoreboardSidebar", index = 4, at = @At(value = "INVOKE", ordinal = 0,
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V"))
	private int fracturia$scoreboardTitle(int color) {
		return HudTexts.scoreboardTitleColor(color);
	}
}
