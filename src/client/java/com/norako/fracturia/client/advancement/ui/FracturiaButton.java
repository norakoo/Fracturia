package com.norako.fracturia.client.advancement.ui;

import com.norako.fracturia.client.advancement.sound.AdvancementSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;

/**
 * Bouton au style Fracturia : cadre sombre, bordure dorée qui apparaît en fondu au survol.
 */
public class FracturiaButton extends AbstractButton {
	private static final int TEXT_COLOR = 0xFFE6E1F5;
	private static final int TEXT_COLOR_HOVERED = 0xFFF3D68A;

	private static final float HOVER_SPEED = 16.0f;

	private final Runnable action;
	private final UiAnimation.FrameClock clock = new UiAnimation.FrameClock();
	/** Survol animé, entre 0 et 1. */
	private float hover;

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
		hover = UiAnimation.approach(hover, isHoveredOrFocused() ? 1.0f : 0.0f, HOVER_SPEED, clock.tick());
		UiRect rect = new UiRect(getX(), getY(), getWidth(), getHeight());
		FracturiaUiSprites.draw(graphics, FracturiaUiSprites.BUTTON, rect);
		if (hover > 0.01f) {
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, FracturiaUiSprites.BUTTON_HOVERED, rect.x(), rect.y(), rect.width(), rect.height(), hover);
		}
		var font = Minecraft.getInstance().font;
		int textY = getY() + (getHeight() - font.lineHeight) / 2 + 1;
		graphics.centeredText(font, getMessage(), rect.centerX(), textY, ARGB.srgbLerp(hover, TEXT_COLOR, TEXT_COLOR_HOVERED));
	}

	/** Petit clic discret à la place du clic de bouton de Minecraft. */
	@Override
	public void playDownSound(SoundManager soundManager) {
		AdvancementSounds.play(AdvancementSounds.BUTTON);
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		defaultButtonNarrationText(output);
	}
}
