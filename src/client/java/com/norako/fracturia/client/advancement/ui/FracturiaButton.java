package com.norako.fracturia.client.advancement.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;

/**
 * Bouton au style Fracturia : cadre sombre, bordure dorée au survol.
 */
public class FracturiaButton extends AbstractButton {
	private static final int TEXT_COLOR = 0xFFE6E1F5;
	private static final int TEXT_COLOR_HOVERED = 0xFFF3D68A;

	private final Runnable action;

	public FracturiaButton(UiRect rect, Component message, Runnable action) {
		super(rect.x(), rect.y(), rect.width(), rect.height(), message);
		this.action = action;
	}

	@Override
	public void onPress(InputWithModifiers input) {
		action.run();
	}

	@Override
	protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		boolean highlighted = isHoveredOrFocused();
		UiRect rect = new UiRect(getX(), getY(), getWidth(), getHeight());
		FracturiaUiSprites.draw(graphics, highlighted ? FracturiaUiSprites.BUTTON_HOVERED : FracturiaUiSprites.BUTTON, rect);
		var font = Minecraft.getInstance().font;
		int textY = getY() + (getHeight() - font.lineHeight) / 2 + 1;
		graphics.centeredText(font, getMessage(), rect.centerX(), textY, highlighted ? TEXT_COLOR_HOVERED : TEXT_COLOR);
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		defaultButtonNarrationText(output);
	}
}
