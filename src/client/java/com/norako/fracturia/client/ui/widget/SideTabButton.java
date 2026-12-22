package com.norako.fracturia.client.ui.widget;

import com.norako.fracturia.client.screen.advancement.ui.AdvancementSprites;
import com.norako.fracturia.client.ui.UiAnimation;
import com.norako.fracturia.client.ui.UiRect;
import com.norako.fracturia.client.ui.UiSounds;
import com.norako.fracturia.client.ui.text.UiText;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

/**
 * Onglet d'une barre latérale : icône (sprite 12 x 12) et nom, même cadre que les catégories du menu des
 * avancements. En mode compact, seule l'icône est affichée et le nom passe en infobulle.
 * Le survol s'anime en fondu ; l'onglet choisi est doré, avec un petit repère à droite.
 */
public class SideTabButton extends AbstractButton {
	private static final int NAME_COLOR = 0xFFE6E1F5;
	private static final int NAME_COLOR_SELECTED = 0xFFF3D68A;
	private static final float ANIMATION_SPEED = 14.0f;

	private static final int ICON_SIZE = 12;

	private final Identifier icon;
	private final boolean selected;
	private final boolean compact;
	private final Runnable onSelect;
	private final UiAnimation.FrameClock clock = new UiAnimation.FrameClock();
	private float hover;

	public SideTabButton(UiRect rect, Component name, Identifier icon, boolean selected, boolean compact, Runnable onSelect) {
		super(rect.x(), rect.y(), rect.width(), rect.height(), name);
		this.icon = icon;
		this.selected = selected;
		this.compact = compact;
		this.onSelect = onSelect;
		if (compact) {
			setTooltip(Tooltip.create(name));
		}
	}

	@Override
	public void onPress(InputWithModifiers input) {
		if (!selected) {
			onSelect.run();
		}
	}

	@Override
	protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		float dt = clock.tick();
		hover = UiAnimation.approach(hover, isHoveredOrFocused() && !selected ? 1.0f : 0.0f, ANIMATION_SPEED, dt);
		int x = getX();
		int y = getY();
		int w = getWidth();
		int h = getHeight();

		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, AdvancementSprites.TAB, x, y, w, h);
		if (hover > 0.01f) {
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, AdvancementSprites.TAB_HOVERED, x, y, w, h, hover);
		}
		if (selected) {
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, AdvancementSprites.TAB_SELECTED, x, y, w, h);
			int marker = AdvancementSprites.TAB_MARKER_SIZE;
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, AdvancementSprites.TAB_MARKER, x + w - marker / 2 - 1, y + (h - marker) / 2, marker, marker);
		}

		int shift = Math.round(hover * 2.0f);
		if (compact) {
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, icon, x + (w - ICON_SIZE) / 2, y + (h - ICON_SIZE) / 2, ICON_SIZE, ICON_SIZE);
			return;
		}
		int iconX = x + 6 + shift;
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, icon, iconX, y + (h - ICON_SIZE) / 2, ICON_SIZE, ICON_SIZE);
		Font font = Minecraft.getInstance().font;
		int textX = iconX + ICON_SIZE + 6;
		int color = selected ? NAME_COLOR_SELECTED : ARGB.srgbLerp(hover, 0xFFB9B2D6, NAME_COLOR);
		graphics.text(font, UiText.ellipsize(font, getMessage(), x + w - 8 - textX), textX, y + (h - font.lineHeight) / 2 + 1, color, true);
	}

	@Override
	public void playDownSound(SoundManager soundManager) {
		if (!selected) {
			UiSounds.play(UiSounds.BUTTON);
		}
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		defaultButtonNarrationText(output);
	}
}
