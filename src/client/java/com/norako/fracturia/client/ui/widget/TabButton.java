package com.norako.fracturia.client.ui.widget;

import com.norako.fracturia.client.ui.UiAnimation;
import com.norako.fracturia.client.ui.UiRect;
import com.norako.fracturia.client.ui.UiSounds;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;

/**
 * Onglet de haut d'écran : un simple texte, souligné d'un trait doré qui s'ouvre depuis le centre
 * quand l'onglet est choisi. Le survol et la sélection s'animent en fondu.
 */
public class TabButton extends AbstractButton {
	private static final int TEXT_COLOR = 0xFF9C95BA;
	private static final int TEXT_COLOR_HOVERED = 0xFFE6E1F5;
	private static final int TEXT_COLOR_SELECTED = 0xFFF3D68A;
	private static final int LINE_COLOR = 0xFFC9A24A;
	private static final int LINE_HOVER_COLOR = 0x9C7BEA;
	private static final float ANIMATION_SPEED = 14.0f;

	private final BooleanSupplier selected;
	private final Runnable onSelect;
	private final UiAnimation.FrameClock clock = new UiAnimation.FrameClock();
	private float hover;
	private float selection;

	public TabButton(UiRect rect, Component message, BooleanSupplier selected, Runnable onSelect) {
		super(rect.x(), rect.y(), rect.width(), rect.height(), message);
		this.selected = selected;
		this.onSelect = onSelect;
		this.selection = selected.getAsBoolean() ? 1.0f : 0.0f;
	}

	/** Largeur conseillée pour un texte donné (texte + marges). */
	public static int widthFor(Font font, Component message) {
		return font.width(message) + 16;
	}

	@Override
	public void onPress(InputWithModifiers input) {
		if (!selected.getAsBoolean()) {
			onSelect.run();
		}
	}

	@Override
	protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		float dt = clock.tick();
		boolean isSelected = selected.getAsBoolean();
		hover = UiAnimation.approach(hover, isHoveredOrFocused() && !isSelected ? 1.0f : 0.0f, ANIMATION_SPEED, dt);
		selection = UiAnimation.approach(selection, isSelected ? 1.0f : 0.0f, ANIMATION_SPEED, dt);

		Font font = Minecraft.getInstance().font;
		int color = ARGB.srgbLerp(hover, TEXT_COLOR, TEXT_COLOR_HOVERED);
		color = ARGB.srgbLerp(selection, color, TEXT_COLOR_SELECTED);
		int textY = getY() + (getHeight() - font.lineHeight) / 2;
		graphics.centeredText(font, getMessage(), getX() + getWidth() / 2, textY, color);

		// Trait sous le texte : violet discret au survol, doré et plein quand l'onglet est choisi.
		int center = getX() + getWidth() / 2;
		int lineY = getY() + getHeight() - 2;
		int hoverHalf = Math.round(getWidth() * 0.25f * hover);
		if (hoverHalf > 0) {
			graphics.fill(center - hoverHalf, lineY, center + hoverHalf, lineY + 1, ARGB.color(0.7f * hover, LINE_HOVER_COLOR));
		}
		int half = Math.round((getWidth() / 2.0f - 4) * selection);
		if (half > 0) {
			graphics.fill(center - half, lineY, center + half, lineY + 1, ARGB.multiplyAlpha(LINE_COLOR, selection));
		}
	}

	@Override
	public void playDownSound(SoundManager soundManager) {
		if (!selected.getAsBoolean()) {
			UiSounds.play(UiSounds.BUTTON);
		}
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		defaultButtonNarrationText(output);
	}
}
