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
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/**
 * Grand bouton mis en valeur : cadre Fracturia entouré d'un halo violet qui pulse, un objet en
 * icône à gauche, un titre doré et une ligne de description. Sert aux entrées importantes
 * (par exemple l'onglet spécial du menu pause).
 */
public class FeaturedButton extends AbstractButton {
	private static final int TITLE_COLOR = 0xFFF3D68A;
	private static final int TITLE_COLOR_HOVERED = 0xFFFFF0C0;
	private static final int SUBTITLE_COLOR = 0xFFB8AED6;
	private static final int GLOW_COLOR = 0xB08CFF;
	private static final float HOVER_SPEED = 12.0f;
	private static final float PULSE_SPEED = 2.2f;
	private static final int GLOW_LAYERS = 4;

	private final Component subtitle;
	private final ItemStack icon;
	private final Runnable action;
	private final UiAnimation.FrameClock clock = new UiAnimation.FrameClock();
	private float hover;
	private float time;

	public FeaturedButton(UiRect rect, Component title, Component subtitle, ItemStack icon, Runnable action) {
		super(rect.x(), rect.y(), rect.width(), rect.height(), title);
		this.subtitle = subtitle;
		this.icon = icon;
		this.action = action;
	}

	@Override
	public void onPress(InputWithModifiers input) {
		action.run();
	}

	@Override
	protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		float dt = clock.tick();
		time += dt;
		hover = UiAnimation.approach(hover, isHoveredOrFocused() ? 1.0f : 0.0f, HOVER_SPEED, dt);

		// Halo : quelques contours de plus en plus larges et transparents, qui pulsent (plus fort au survol).
		float pulse = 0.5f + 0.5f * Mth.sin(time * PULSE_SPEED);
		float strength = (0.35f + 0.25f * pulse) * (active ? 1.0f : 0.3f) + 0.3f * hover;
		for (int i = 1; i <= GLOW_LAYERS; i++) {
			float alpha = strength * (1.0f - (i - 1) / (float) GLOW_LAYERS) * 0.6f;
			graphics.outline(getX() - i, getY() - i, getWidth() + 2 * i, getHeight() + 2 * i, ARGB.color(alpha, GLOW_COLOR));
		}

		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, UiSprites.BUTTON, getX(), getY(), getWidth(), getHeight());
		if (hover > 0.01f) {
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, UiSprites.BUTTON_HOVERED, getX(), getY(), getWidth(), getHeight(), hover);
		}

		var font = Minecraft.getInstance().font;
		int iconX = getX() + 10;
		int iconY = getY() + (getHeight() - 16) / 2;
		graphics.fakeItem(icon, iconX, iconY);

		int textLeft = iconX + 16 + 10;
		int textWidth = getX() + getWidth() - 8 - textLeft;
		int blockHeight = font.lineHeight * 2 + 3;
		int titleY = getY() + (getHeight() - blockHeight) / 2 + 1;
		int titleColor = ARGB.srgbLerp(hover, TITLE_COLOR, TITLE_COLOR_HOVERED);
		graphics.text(font, UiText.ellipsize(font, getMessage(), textWidth), textLeft, titleY, active ? titleColor : 0xFF8A82A8);
		graphics.text(font, UiText.ellipsize(font, subtitle, textWidth), textLeft, titleY + font.lineHeight + 3, SUBTITLE_COLOR);
	}

	@Override
	public void playDownSound(SoundManager soundManager) {
		UiSounds.play(UiSounds.BUTTON);
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		defaultButtonNarrationText(output);
	}
}
