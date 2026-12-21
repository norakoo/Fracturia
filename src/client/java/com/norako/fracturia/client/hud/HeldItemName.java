package com.norako.fracturia.client.hud;

import com.norako.fracturia.client.ui.UiSprites;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;

/**
 * Nom de l'objet tenu (au-dessus de la barre quand on change d'objet) : dans un petit cartouche
 * d'infobulle Fracturia au lieu du rectangle noir de Minecraft. Le fondu de Minecraft est gardé.
 */
public final class HeldItemName {
	private HeldItemName() {
	}

	/** Remplace {@code GuiGraphicsExtractor.textWithBackdrop} dans {@code Hud.extractSelectedItemName}. */
	public static void extract(GuiGraphicsExtractor graphics, Font font, Component name, int x, int y, int width, int color) {
		float alpha = ARGB.alpha(color) / 255.0f;
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, UiSprites.TOOLTIP, x - 5, y - 4, width + 10, 16, alpha * 0.92f);
		graphics.text(font, name, x, y, color, true);
	}
}
