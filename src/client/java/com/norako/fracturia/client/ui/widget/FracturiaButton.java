package com.norako.fracturia.client.ui.widget;

import com.norako.fracturia.client.ui.UiAnimation;
import com.norako.fracturia.client.ui.UiRect;
import com.norako.fracturia.client.ui.UiSounds;
import com.norako.fracturia.client.ui.UiSprites;
import com.norako.fracturia.client.ui.text.UiText;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

/**
 * Bouton au style Fracturia : cadre sombre, bordure dorée qui apparaît en fondu au survol.
 * Peut afficher une petite icône à gauche (sprite de 12 x 12 pixels d'interface).
 */
public class FracturiaButton extends AbstractButton {
	private static final int TEXT_COLOR = 0xFFE6E1F5;
	private static final int TEXT_COLOR_HOVERED = 0xFFF3D68A;

	private static final float HOVER_SPEED = 16.0f;

	public static final int ICON_SIZE = 12;
	private static final int ICON_MARGIN = 6;

	private final Runnable action;
	private final Identifier icon;
	private final UiAnimation.FrameClock clock = new UiAnimation.FrameClock();
	/** Survol animé, entre 0 et 1. */
	private float hover;

	public FracturiaButton(UiRect rect, Component message, Runnable action) {
		this(rect, message, null, action);
	}

	/** @param icon sprite de l'icône (par exemple {@link UiSprites#ICON_PLAY}), ou {@code null} */
	public FracturiaButton(UiRect rect, Component message, Identifier icon, Runnable action) {
		super(rect.x(), rect.y(), rect.width(), rect.height(), message);
		this.action = action;
		this.icon = icon;
	}

	@Override
	public void onPress(InputWithModifiers input) {
		action.run();
	}

	@Override
	protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		hover = UiAnimation.approach(hover, isHoveredOrFocused() ? 1.0f : 0.0f, HOVER_SPEED, clock.tick());
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, UiSprites.BUTTON, getX(), getY(), getWidth(), getHeight());
		if (hover > 0.01f) {
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, UiSprites.BUTTON_HOVERED, getX(), getY(), getWidth(), getHeight(), hover);
		}
		if (icon != null) {
			int iconY = getY() + (getHeight() - ICON_SIZE) / 2;
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, icon, getX() + ICON_MARGIN, iconY, ICON_SIZE, ICON_SIZE, active ? 1.0f : 0.4f);
		}
		var font = Minecraft.getInstance().font;
		int textY = getY() + (getHeight() - font.lineHeight) / 2 + 1;
		int color = ARGB.srgbLerp(hover, TEXT_COLOR, TEXT_COLOR_HOVERED);
		// Texte centré sur le bouton ; s'il touche l'icône, centré dans la place à sa droite (et coupé si besoin).
		int textLeft = getX() + 4;
		if (icon != null) {
			int iconRight = getX() + ICON_MARGIN + ICON_SIZE + 3;
			if (getX() + (getWidth() - font.width(getMessage())) / 2 < iconRight) {
				textLeft = iconRight;
			}
		}
		int textRight = getX() + getWidth() - 4;
		var text = UiText.ellipsize(font, getMessage(), textRight - textLeft);
		int textX = textLeft == getX() + 4
			? getX() + (getWidth() - font.width(text)) / 2
			: textLeft + (textRight - textLeft - font.width(text)) / 2;
		graphics.text(font, text, textX, textY, color);
	}

	/** Petit clic discret à la place du clic de bouton de Minecraft. */
	@Override
	public void playDownSound(SoundManager soundManager) {
		UiSounds.play(UiSounds.BUTTON);
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		defaultButtonNarrationText(output);
	}
}
