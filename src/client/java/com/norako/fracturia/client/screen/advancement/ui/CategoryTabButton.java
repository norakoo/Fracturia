package com.norako.fracturia.client.screen.advancement.ui;

import com.norako.fracturia.client.screen.advancement.category.CategoryState;
import com.norako.fracturia.client.screen.advancement.sound.AdvancementSounds;
import com.norako.fracturia.client.ui.UiAnimation;
import com.norako.fracturia.client.ui.UiRect;
import com.norako.fracturia.client.ui.text.UiText;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.util.ARGB;

/**
 * Onglet de catégorie de la barre latérale : icône, nom, description et progression.
 * Le survol et la sélection s'animent en fondu.
 */
public class CategoryTabButton extends AbstractButton {
	/** Hauteur minimale pour afficher la description sous le nom. */
	public static final int DESCRIPTION_MIN_HEIGHT = 28;

	private static final int NAME_COLOR = 0xFFE6E1F5;
	private static final int NAME_COLOR_SELECTED = 0xFFF3D68A;
	private static final int DESCRIPTION_COLOR = 0xFF8F88AE;
	private static final int PROGRESS_BACK = 0x80000000;
	private static final int PROGRESS_COLOR = 0xFF8C6FE0;
	private static final int PROGRESS_COLOR_DONE = 0xFFC9A24A;
	private static final float ANIMATION_SPEED = 14.0f;
	private static final float PROGRESS_SPEED = 5.0f;

	private final Supplier<CategoryState> state;
	private final BooleanSupplier selected;
	private final Runnable onSelect;
	private final UiAnimation.FrameClock clock = new UiAnimation.FrameClock();
	private float hover;
	private float selection;
	/** Progression affichée, qui rejoint en douceur la vraie progression. */
	private float shownRatio;
	/** Survolé à l'image précédente : le son de survol ne joue qu'à l'entrée de la souris. */
	private boolean wasHovered;

	public CategoryTabButton(UiRect rect, Supplier<CategoryState> state, BooleanSupplier selected, Runnable onSelect) {
		super(rect.x(), rect.y(), rect.width(), rect.height(), state.get().category().name());
		this.state = state;
		this.selected = selected;
		this.onSelect = onSelect;
		this.selection = selected.getAsBoolean() ? 1.0f : 0.0f;
	}

	@Override
	public void onPress(InputWithModifiers input) {
		onSelect.run();
	}

	@Override
	protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		float dt = clock.tick();
		boolean isSelected = selected.getAsBoolean();
		boolean hoveredNow = isHovered();
		if (hoveredNow && !wasHovered && !isSelected) {
			AdvancementSounds.playTabHover();
		}
		wasHovered = hoveredNow;
		hover = UiAnimation.approach(hover, isHoveredOrFocused() && !isSelected ? 1.0f : 0.0f, ANIMATION_SPEED, dt);
		selection = UiAnimation.approach(selection, isSelected ? 1.0f : 0.0f, ANIMATION_SPEED, dt);

		CategoryState current = state.get();
		shownRatio = UiAnimation.approach(shownRatio, current.ratio(), PROGRESS_SPEED, dt);
		Font font = Minecraft.getInstance().font;
		int x = getX();
		int y = getY();
		int w = getWidth();
		int h = getHeight();

		// Cadre : base, puis survol et sélection en fondu par-dessus.
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, AdvancementSprites.TAB, x, y, w, h);
		if (hover > 0.01f) {
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, AdvancementSprites.TAB_HOVERED, x, y, w, h, hover);
		}
		if (selection > 0.01f) {
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, AdvancementSprites.TAB_SELECTED, x, y, w, h, selection);
			int marker = AdvancementSprites.TAB_MARKER_SIZE;
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, AdvancementSprites.TAB_MARKER,
				x + w - marker / 2 - 1, y + (h - marker) / 2, marker, marker, selection);
		}

		// Icône, légèrement décalée au survol.
		int shift = Math.round(hover * 2.0f);
		int iconX = x + 6 + shift;
		graphics.item(current.category().icon(), iconX, y + (h - 16) / 2);

		// Textes.
		int textX = iconX + 16 + 6;
		int textWidth = x + w - 8 - textX;
		boolean withDescription = h >= DESCRIPTION_MIN_HEIGHT && !current.category().description().getString().isEmpty();
		int textBlock = withDescription ? font.lineHeight * 2 + 1 : font.lineHeight;
		int nameY = y + (h - textBlock) / 2;
		int nameColor = ARGB.srgbLerp(selection, NAME_COLOR, NAME_COLOR_SELECTED);
		graphics.text(font, UiText.ellipsize(font, current.category().name(), textWidth), textX, nameY, nameColor, true);
		if (withDescription) {
			graphics.text(font, UiText.ellipsize(font, current.category().description(), textWidth), textX, nameY + font.lineHeight + 1, DESCRIPTION_COLOR, false);
		}

		// Progression : fine barre en bas de l'onglet, si l'arbre contient des avancements.
		if (current.total() > 0) {
			int barX = textX;
			int barW = textWidth;
			int barY = y + h - 4;
			graphics.fill(barX, barY, barX + barW, barY + 1, PROGRESS_BACK);
			int filled = Math.round(barW * shownRatio);
			if (filled > 0) {
				graphics.fill(barX, barY, barX + filled, barY + 1, current.obtained() == current.total() ? PROGRESS_COLOR_DONE : PROGRESS_COLOR);
			}
		}
	}

	/** Pas de clic de bouton : la sélection de catégorie joue son propre son. */
	@Override
	public void playDownSound(SoundManager soundManager) {
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		defaultButtonNarrationText(output);
	}
}
