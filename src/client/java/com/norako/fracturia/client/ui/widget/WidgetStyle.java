package com.norako.fracturia.client.ui.widget;

import com.norako.fracturia.client.ui.StyledScreens;
import com.norako.fracturia.client.ui.UiSprites;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.ARGB;

/**
 * Habillage Fracturia des widgets de Minecraft (boutons, boutons à choix, curseurs, champs de
 * texte), utilisé par les mixins {@code WidgetStyle*Mixin}. Seule l'apparence change : le
 * comportement des widgets reste celui de Minecraft.
 *
 * <p>L'habillage s'applique aux écrans listés dans {@link StyledScreens} ; les prochains écrans
 * refaits s'y ajoutent.
 */
public final class WidgetStyle {
	private static final float DISABLED_ALPHA = 0.45f;
	private static final int TRACK_FILL = 0x7A5AC8;
	private static final int TRACK_FILL_ALPHA_IDLE = 0x55;
	private static final int TRACK_FILL_ALPHA_HOVER = 0x88;
	private static final int HANDLE_BORDER = 0xFF1A1030;
	private static final int HANDLE_COLOR = 0xFFB79CFF;
	private static final int HANDLE_COLOR_ACTIVE = 0xFFF3D68A;
	private static final int FIELD_BACK = 0xFF0C0716;
	private static final int FIELD_BORDER = 0xFF4A3A78;
	private static final int FIELD_BORDER_FOCUSED = 0xFFC9A24A;
	public static final int HANDLE_WIDTH = 6;

	private WidgetStyle() {
	}

	/** Vrai si les widgets de Minecraft doivent prendre le style Fracturia sur l'écran actuel. */
	public static boolean enabled() {
		return StyledScreens.isShowing();
	}

	/**
	 * Cadre de bouton : sombre, bordure dorée en fondu au survol, estompé s'il est désactivé.
	 *
	 * @param hover survol animé, entre 0 et 1
	 */
	public static void button(GuiGraphicsExtractor graphics, int x, int y, int width, int height, float hover, boolean active, float alpha) {
		float base = active ? alpha : alpha * DISABLED_ALPHA;
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, UiSprites.BUTTON, x, y, width, height, base);
		if (active && hover > 0.01f) {
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, UiSprites.BUTTON_HOVERED, x, y, width, height, hover * alpha);
		}
	}

	/**
	 * Curseur : cadre de bouton, partie remplie en violet jusqu'à la poignée, poignée fine
	 * (lilas, dorée au survol ou pendant le réglage).
	 *
	 * @param value position de 0 à 1
	 */
	public static void slider(GuiGraphicsExtractor graphics, int x, int y, int width, int height, double value, float hover, boolean active, boolean grabbed, float alpha) {
		button(graphics, x, y, width, height, hover, active, alpha);
		int handleX = x + (int) Math.round(value * (width - HANDLE_WIDTH));
		int fillAlpha = Math.round((TRACK_FILL_ALPHA_IDLE + (TRACK_FILL_ALPHA_HOVER - TRACK_FILL_ALPHA_IDLE) * hover) * alpha * (active ? 1.0f : DISABLED_ALPHA));
		if (handleX > x + 2) {
			graphics.fill(x + 2, y + 2, handleX, y + height - 2, ARGB.color(fillAlpha, TRACK_FILL));
		}
		float handleAlpha = active ? alpha : alpha * DISABLED_ALPHA;
		int color = active && (grabbed || hover > 0.5f) ? HANDLE_COLOR_ACTIVE : HANDLE_COLOR;
		graphics.fill(handleX, y + 1, handleX + HANDLE_WIDTH, y + height - 1, ARGB.multiplyAlpha(HANDLE_BORDER, handleAlpha));
		graphics.fill(handleX + 1, y + 2, handleX + HANDLE_WIDTH - 1, y + height - 2, ARGB.multiplyAlpha(color, handleAlpha));
	}

	/** Champ de texte : fond très sombre, bordure violette, dorée quand on écrit dedans. */
	public static void field(GuiGraphicsExtractor graphics, int x, int y, int width, int height, boolean focused, boolean active) {
		float alpha = active ? 1.0f : DISABLED_ALPHA;
		graphics.fill(x, y, x + width, y + height, ARGB.multiplyAlpha(focused ? FIELD_BORDER_FOCUSED : FIELD_BORDER, alpha));
		graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, ARGB.multiplyAlpha(FIELD_BACK, alpha));
	}
}
