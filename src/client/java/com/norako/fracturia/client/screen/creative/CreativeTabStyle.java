package com.norako.fracturia.client.screen.creative;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.client.ui.UiAnimation;
import com.norako.fracturia.client.ui.UiSprites;
import com.norako.fracturia.registry.FracturiaCreativeTabs;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.item.CreativeModeTab;

/**
 * Onglets du mode créatif façon Firmament : les onglets au repos sont des boutons sombres un peu
 * en retrait, le survol allume un liseré doré en fondu, et l'onglet choisi rejoint le panneau,
 * souligné d'un trait doré qui s'ouvre depuis le centre. L'onglet Fracturia est mis en valeur
 * par un halo violet qui respire derrière son icône.
 *
 * <p>Les zones de clic restent celles de Minecraft (26 x 32 au-dessus ou au-dessous du panneau).
 */
public final class CreativeTabStyle {
	private static final Identifier GLOW = Fracturia.id("textures/gui/firmament/glow.png");
	private static final int GLOW_TEXTURE = 64;
	private static final int GLOW_COLOR = 0x8C6FE0;
	private static final int WIDTH = 26;
	/** Hauteur d'un onglet au repos, et de l'onglet choisi (qui chevauche le bord du panneau). */
	private static final int HEIGHT = 26;
	private static final int SELECTED_HEIGHT = 31;
	private static final int OVERLAP = 3;
	private static final int TAB_BACK = 0xEB0C0A1A;
	private static final int TAB_BORDER = 0xFF8C6FE0;
	private static final int LINE_COLOR = 0xFFC9A24A;
	private static final int LINE_SHINE = 0xFFF3D68A;
	private static final float SPEED = 14.0f;

	private static final UiAnimation.FrameClock CLOCK = new UiAnimation.FrameClock();
	private static final Map<CreativeModeTab, float[]> STATES = new IdentityHashMap<>();
	private static float dt;

	private CreativeTabStyle() {
	}

	/** À appeler une fois par image, avant de dessiner les onglets. */
	public static void beginFrame() {
		dt = CLOCK.tick();
	}

	/**
	 * Dessine un onglet.
	 *
	 * @param x bord gauche de la zone de clic, en coordonnées d'écran
	 * @param panelEdge bord du panneau contre lequel l'onglet est posé (haut ou bas)
	 */
	public static void extract(GuiGraphicsExtractor graphics, CreativeModeTab tab, int x, int panelEdge, boolean top, boolean selected,
		boolean hovered) {
		float[] state = STATES.computeIfAbsent(tab, t -> new float[] {0.0f, selected ? 1.0f : 0.0f});
		state[0] = UiAnimation.approach(state[0], hovered && !selected ? 1.0f : 0.0f, SPEED, dt);
		state[1] = UiAnimation.approach(state[1], selected ? 1.0f : 0.0f, SPEED, dt);
		float hover = state[0];
		float selection = state[1];

		int iconY;
		if (selected) {
			int y0 = top ? panelEdge - SELECTED_HEIGHT + OVERLAP : panelEdge - OVERLAP;
			int y1 = y0 + SELECTED_HEIGHT;
			graphics.fill(x, y0, x + WIDTH, y1, TAB_BACK);
			int outer = top ? y0 : y1 - 1;
			int innerFrom = top ? y0 : panelEdge;
			int innerTo = top ? panelEdge : y1;
			graphics.fill(x, innerFrom, x + 1, innerTo, TAB_BORDER);
			graphics.fill(x + WIDTH - 1, innerFrom, x + WIDTH, innerTo, TAB_BORDER);
			graphics.fill(x, outer, x + WIDTH, outer + 1, TAB_BORDER);
			// Le trait doré, côté extérieur, s'ouvre depuis le centre.
			int center = x + WIDTH / 2;
			int half = Math.round((WIDTH / 2.0f - 3) * selection);
			int lineY = top ? y0 + 2 : y1 - 4;
			if (half > 0) {
				graphics.fill(center - half, lineY, center + half, lineY + 2, ARGB.multiplyAlpha(LINE_COLOR, selection));
				graphics.fill(center - half, lineY, center + half, lineY + 1, ARGB.multiplyAlpha(LINE_SHINE, selection));
			}
			iconY = top ? y0 + 9 : y1 - 9 - 16;
		} else {
			int y0 = top ? panelEdge - HEIGHT - 1 : panelEdge + 1;
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, UiSprites.BUTTON, x, y0, WIDTH, HEIGHT);
			if (hover > 0.01f) {
				graphics.blitSprite(RenderPipelines.GUI_TEXTURED, UiSprites.BUTTON_HOVERED, x, y0, WIDTH, HEIGHT, hover);
			}
			iconY = y0 + (HEIGHT - 16) / 2 + Math.round(top ? -hover : hover);
		}

		int iconX = x + WIDTH / 2 - 8;
		if (tab == FracturiaCreativeTabs.MAIN) {
			float time = (Util.getMillis() % 600_000L) / 1000.0f;
			float pulse = 0.5f + 0.5f * Mth.sin(time * 2.2f);
			int size = 34 + Math.round(6 * pulse);
			graphics.blit(RenderPipelines.GUI_TEXTURED, GLOW, iconX + 8 - size / 2, iconY + 8 - size / 2, 0.0f, 0.0f, size, size,
				GLOW_TEXTURE, GLOW_TEXTURE, GLOW_TEXTURE, GLOW_TEXTURE, ARGB.color(0.6f + 0.35f * pulse, GLOW_COLOR));
		}
		graphics.item(tab.getIconItem(), iconX, iconY);
	}
}
