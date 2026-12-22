package com.norako.fracturia.client.screen.firmament.dimension;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fStack;

/**
 * Dessine un cube en vue isométrique (dessus + deux côtés), une texture par face.
 *
 * <p>Chaque face est un carré de texture déformé par une transformation 2D (cisaillement) : on
 * garde les pixels nets de Minecraft sans aucun modèle 3D. Le dessus est éclairé, le côté gauche
 * un peu moins, le côté droit est dans l'ombre.
 */
public final class CubeRenderer {
	private static final float TOP_LIGHT = 1.0f;
	private static final float LEFT_LIGHT = 0.78f;
	private static final float RIGHT_LIGHT = 0.58f;
	/** Hauteur des côtés par rapport à la demi-largeur du cube. */
	public static final float SIDE_RATIO = 1.15f;
	/** Les faces débordent très légèrement les unes sur les autres pour qu'aucun interstice n'apparaisse. */
	private static final float OVERLAP = 1.01f;

	private CubeRenderer() {
	}

	/** Hauteur totale du cube à l'écran pour une demi-largeur donnée. */
	public static float height(float halfWidth) {
		return halfWidth + halfWidth * SIDE_RATIO;
	}

	/**
	 * @param centerX    centre horizontal du cube
	 * @param top        haut du cube (pointe du dessus)
	 * @param halfWidth  demi-largeur du cube
	 * @param light      luminosité générale (1 = normal ; faible pour une dimension inconnue)
	 * @param alpha      opacité
	 */
	public static void draw(GuiGraphicsExtractor graphics, CubeStyle style, float centerX, float top, float halfWidth, float light, float alpha) {
		float w = halfWidth;
		float h = halfWidth / 2.0f;
		float side = halfWidth * SIDE_RATIO;
		float middleY = top + h;
		int size = style.size();

		// Côté gauche : du coin gauche vers l'avant, puis vers le bas.
		face(graphics, style.left(), size, shade(light * LEFT_LIGHT, alpha), centerX - w, middleY, w, h, 0, side);
		// Côté droit : du coin avant vers la droite, puis vers le bas.
		face(graphics, style.right(), size, shade(light * RIGHT_LIGHT, alpha), centerX, middleY + h, w, -h, 0, side);
		// Dessus : de la pointe du haut vers la droite et vers la gauche.
		face(graphics, style.top(), size, shade(light * TOP_LIGHT, alpha), centerX, top, w, h, -w, h);
	}

	/**
	 * Une face : le parallélogramme d'origine (ox, oy) engendré par les vecteurs a (sens de la
	 * largeur de la texture) et b (sens de sa hauteur).
	 */
	private static void face(GuiGraphicsExtractor graphics, Identifier texture, int size, int color,
		float ox, float oy, float ax, float ay, float bx, float by) {
		Matrix3x2fStack pose = graphics.pose();
		float scale = OVERLAP / size;
		pose.pushMatrix();
		pose.mul(new Matrix3x2f(ax * scale, ay * scale, bx * scale, by * scale, ox, oy));
		graphics.blit(RenderPipelines.GUI_TEXTURED, texture, 0, 0, 0.0f, 0.0f, size, size, size, size, size, size, color);
		pose.popMatrix();
	}

	private static int shade(float light, float alpha) {
		int value = Math.round(255 * Math.min(1.0f, light));
		return ARGB.color(Math.round(alpha * 255), value, value, value);
	}
}
