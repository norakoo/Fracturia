package com.norako.fracturia.client.dimension.sift.entity.harmonizer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.norako.fracturia.Fracturia;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Des formes unies faites de rectangles, pour les effets de l'Harmonizer et des Fredonneurs. La lumière s'ajoute à ce qui est derrière elle ;
 * les formes pleines le cachent.
 */
public final class LightShapes {
	/** N'importe quel point tout blanc de sa silhouette. */
	private static final RenderType SOLID = RenderTypes.entityTranslucentEmissive(Fracturia.id("textures/entity/sift/harmonizer/harmonizer_flash.png"));
	private static final float U = 24.0F / 128.0F;
	private static final float V = 24.0F / 128.0F;

	private static final int BALL_SLICES = 14;
	private static final int BALL_STACKS = 8;
	/** Une boule est faite de couches de plus en plus petites, pour briller davantage au centre. */
	private static final int BALL_LAYERS = 4;

	private record Quad(Vector3f a, Vector3f b, Vector3f c, Vector3f d, int color) {
	}

	private final List<Quad> glow = new ArrayList<>();
	private final List<Quad> solid = new ArrayList<>();

	/** Un bloc quelconque : son centre, et ses trois demi-côtés. */
	public void box(boolean lit, Vector3f center, Vector3f x, Vector3f y, Vector3f z, int color, float alpha) {
		if (alpha <= 0.01F) {
			return;
		}
		List<Quad> quads = lit ? glow : solid;
		int tint = ARGB.color(Math.min(1.0F, alpha), color);
		face(quads, center, x, y, z, tint);
		face(quads, center, y, z, x, tint);
		face(quads, center, z, x, y, tint);
	}

	/** Les deux faces opposées d'un bloc, de part et d'autre de son axe n. */
	private static void face(List<Quad> quads, Vector3f center, Vector3f a, Vector3f b, Vector3f n, int tint) {
		for (int side = -1; side <= 1; side += 2) {
			Vector3f middle = new Vector3f(n).mul(side).add(center);
			Vector3f along = new Vector3f(a).mul(side);
			quads.add(new Quad(
				new Vector3f(middle).sub(along).sub(b), new Vector3f(middle).add(along).sub(b),
				new Vector3f(middle).add(along).add(b), new Vector3f(middle).sub(along).add(b), tint));
		}
	}

	/** Un cube tourné n'importe comment. */
	public void cube(boolean lit, Vector3f center, float size, float spin, int color, float alpha) {
		if (size > 0.0F) {
			Matrix3f turn = new Matrix3f().rotateXYZ(spin, spin * 1.7F, spin * 0.6F).scale(size / 2.0F);
			box(lit, center, turn.getColumn(0, new Vector3f()), turn.getColumn(1, new Vector3f()), turn.getColumn(2, new Vector3f()), color, alpha);
		}
	}

	/** Une baguette carrée d'un point à l'autre. */
	public void rod(boolean lit, Vector3f from, Vector3f to, float width, int color, float alpha) {
		Vector3f along = new Vector3f(to).sub(from).mul(0.5F);
		if (along.lengthSquared() < 1.0E-6F) {
			return;
		}
		Vector3f side = new Vector3f(0.0F, 1.0F, 0.0F).cross(along);
		side = side.lengthSquared() < 1.0E-4F ? new Vector3f(1.0F, 0.0F, 0.0F) : side.normalize();
		Vector3f up = new Vector3f(along).cross(side).normalize().mul(width / 2.0F);
		box(lit, new Vector3f(from).add(along), side.mul(width / 2.0F), up, along, color, alpha);
	}

	/**
	 * Un anneau de blocs dressé sur un plan.
	 *
	 * @param across, over les deux directions du plan, de longueur 1
	 * @param height    hauteur des blocs, vers le haut du plan
	 * @param jagged    de 0, tous pareils, à 1, très irréguliers
	 */
	public void ring(Vector3f center, Vector3f across, Vector3f over, float radius, float height, float thickness, int count, float jagged, int color, float alpha) {
		Vector3f up = new Vector3f(across).cross(over);
		float half = Mth.PI * radius / count * 1.02F;
		for (int i = 0; i < count; i++) {
			float angle = Mth.TWO_PI * i / count;
			float tall = height * (1.0F + jagged * (i * 7 % 5 / 2.0F - 1.0F));
			Vector3f out = new Vector3f(across).mul(Mth.cos(angle)).add(new Vector3f(over).mul(Mth.sin(angle)));
			Vector3f along = new Vector3f(over).mul(Mth.cos(angle)).sub(new Vector3f(across).mul(Mth.sin(angle)));
			Vector3f middle = new Vector3f(out).mul(radius).add(center).add(new Vector3f(up).mul(tall / 2.0F));
			box(true, middle, out.mul(thickness / 2.0F), new Vector3f(up).mul(tall / 2.0F), along.mul(half), color, alpha);
		}
	}

	/** Une boule de lumière, plus forte au centre. */
	public void ball(Vector3f center, float radius, int color, float alpha) {
		if (radius < 0.2F) {
			return;
		}
		for (int layer = 1; layer <= BALL_LAYERS; layer++) {
			shell(center, radius * layer / BALL_LAYERS, color, alpha / BALL_LAYERS);
		}
	}

	public void shell(Vector3f center, float radius, int color, float alpha) {
		if (alpha <= 0.01F || radius < 0.2F) {
			return;
		}
		int tint = ARGB.color(Math.min(1.0F, alpha), color);
		for (int stack = 0; stack < BALL_STACKS; stack++) {
			for (int slice = 0; slice < BALL_SLICES; slice++) {
				glow.add(new Quad(onBall(center, radius, slice, stack), onBall(center, radius, slice + 1, stack),
					onBall(center, radius, slice + 1, stack + 1), onBall(center, radius, slice, stack + 1), tint));
			}
		}
	}

	private static Vector3f onBall(Vector3f center, float radius, int slice, int stack) {
		float turn = Mth.TWO_PI * slice / BALL_SLICES;
		float tilt = Mth.PI * stack / BALL_STACKS;
		return new Vector3f(Mth.cos(turn) * Mth.sin(tilt), Mth.cos(tilt), Mth.sin(turn) * Mth.sin(tilt)).mul(radius).add(center);
	}

	/** Un disque sombre posé à plat : un trou dans le sol. */
	public void hole(Vector3f center, float radius, int color, float alpha) {
		if (radius < 0.2F || alpha <= 0.01F) {
			return;
		}
		int tint = ARGB.color(alpha, color);
		int slices = BALL_SLICES * 2;
		for (int slice = 0; slice < slices; slice += 2) {
			solid.add(new Quad(center, onEdge(center, radius, slice, slices), onEdge(center, radius, slice + 1, slices), onEdge(center, radius, slice + 2, slices), tint));
		}
	}

	private static Vector3f onEdge(Vector3f center, float radius, int slice, int slices) {
		float turn = Mth.TWO_PI * slice / slices;
		return new Vector3f(Mth.cos(turn) * radius, 0.0F, Mth.sin(turn) * radius).add(center);
	}

	public void submit(PoseStack poseStack, OrderedSubmitNodeCollector collector) {
		if (!solid.isEmpty()) {
			collector.submitCustomGeometry(poseStack, SOLID, (pose, buffer) -> draw(solid, pose, buffer, false));
		}
		if (!glow.isEmpty()) {
			collector.submitCustomGeometry(poseStack, RenderTypes.lightning(), (pose, buffer) -> draw(glow, pose, buffer, true));
		}
	}

	private static void draw(List<Quad> quads, PoseStack.Pose pose, VertexConsumer buffer, boolean lit) {
		for (Quad quad : quads) {
			vertex(pose, buffer, quad.a, quad.color, lit);
			vertex(pose, buffer, quad.b, quad.color, lit);
			vertex(pose, buffer, quad.c, quad.color, lit);
			vertex(pose, buffer, quad.d, quad.color, lit);
		}
	}

	private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, Vector3f at, int color, boolean lit) {
		buffer.addVertex(pose, at.x, at.y, at.z).setColor(color);
		if (!lit) {
			buffer.setUv(U, V).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0.0F, 1.0F, 0.0F);
		}
	}
}
