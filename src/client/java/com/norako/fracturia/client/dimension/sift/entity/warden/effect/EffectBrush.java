package com.norako.fracturia.client.dimension.sift.entity.warden.effect;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ARGB;
import org.joml.Vector3f;

/** Dessine des rectangles texturés et lumineux dans le repère donné, visibles des deux côtés. */
record EffectBrush(PoseStack.Pose pose, VertexConsumer buffer) {
	private static final int FULL_BRIGHT = 0xF000F0;

	/** Coins a et b d'un côté (u0 puis u1), c et d de l'autre (u1 puis u0). */
	void quad(Vector3f a, Vector3f b, Vector3f c, Vector3f d, float u0, float u1, float v0, float v1, float alpha) {
		int color = ARGB.white(alpha);
		side(a, b, c, d, u0, u1, v0, v1, color);
		side(b, a, d, c, u1, u0, v0, v1, color);
	}

	/** Carré centré, dans le plan x y. */
	void square(float size, float u0, float u1, float alpha) {
		float half = size / 2.0F;
		quad(new Vector3f(-half, -half, 0.0F), new Vector3f(half, -half, 0.0F), new Vector3f(half, half, 0.0F), new Vector3f(-half, half, 0.0F),
			u0, u1, 1.0F, 0.0F, alpha);
	}

	private void side(Vector3f a, Vector3f b, Vector3f c, Vector3f d, float u0, float u1, float v0, float v1, int color) {
		vertex(a.x, a.y, a.z, u0, v0, color);
		vertex(b.x, b.y, b.z, u1, v0, color);
		vertex(c.x, c.y, c.z, u1, v1, color);
		vertex(d.x, d.y, d.z, u0, v1, color);
	}

	void vertex(float x, float y, float z, float u, float v, int color) {
		buffer.addVertex(pose, x, y, z)
			.setColor(color)
			.setUv(u, v)
			.setOverlay(OverlayTexture.NO_OVERLAY)
			.setLight(FULL_BRIGHT)
			.setNormal(pose, 0.0F, 1.0F, 0.0F);
	}
}
