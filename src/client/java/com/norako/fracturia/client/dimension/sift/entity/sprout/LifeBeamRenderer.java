package com.norako.fracturia.client.dimension.sift.entity.sprout;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.dimension.sift.entity.sprout.LifeBeam;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Dessine un faisceau de vie : un cœur clair et deux brins couleur d'ichor qui s'enroulent autour. */
public final class LifeBeamRenderer {
	/** N'importe quel point de la tête, tout blanc, dans la silhouette du Sprout. */
	private static final RenderType RENDER_TYPE = RenderTypes.entityTranslucentEmissive(Fracturia.id("textures/entity/sift/sprout/sprout_flash.png"));
	private static final float U = 24.0F / 128.0F;
	private static final float V = 24.0F / 64.0F;

	private static final int STEPS_PER_BLOCK = 5;
	private static final float CORE = 0.045F;
	private static final float STRAND = 0.03F;
	/** Écart entre les brins et le cœur, tours par bloc, et ticks pour un tour sur place. */
	private static final float RADIUS = 0.17F;
	private static final float TURNS_PER_BLOCK = 0.5F;
	private static final float SPIN_TICKS = 16.0F;
	/** Couleurs : longueur d'un tour complet en blocs, et durée en ticks. */
	private static final float COLOR_LENGTH = 3.5F;
	private static final float COLOR_TICKS = 16.0F;

	private LifeBeamRenderer() {
	}

	public static void submit(LifeBeam.Shape beam, PoseStack poseStack, SubmitNodeCollector collector) {
		collector.submitCustomGeometry(poseStack, RENDER_TYPE, (pose, buffer) -> draw(beam, pose, buffer));
	}

	private static void draw(LifeBeam.Shape beam, PoseStack.Pose pose, VertexConsumer buffer) {
		Vec3 way = beam.end().subtract(beam.start());
		float length = (float) way.length();
		Vec3 front = way.normalize();
		Vec3 side = front.cross(new Vec3(0.0, 1.0, 0.0));
		side = side.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : side.normalize();
		Vec3 up = side.cross(front);
		Path path = new Path(beam, front, side, up, length);

		int steps = Math.max(1, Mth.ceil(length * STEPS_PER_BLOCK));
		for (int step = 0; step < steps; step++) {
			float from = Mth.lerp((float) step / steps, beam.tail(), beam.head()) * length;
			float to = Mth.lerp((step + 1.0F) / steps, beam.tail(), beam.head()) * length;
			float color = from / COLOR_LENGTH - beam.time() / COLOR_TICKS;
			rod(pose, buffer, path.center(from), path.center(to), side, up, CORE * beam.width(), ARGB.srgbLerp(0.6F, IchorColors.at(color), -1));
			for (int strand = 0; strand < 2; strand++) {
				float half = strand / 2.0F;
				rod(pose, buffer, path.strand(from, half), path.strand(to, half), side, up, STRAND * beam.width(), IchorColors.at(color + half));
			}
		}
	}

	/** Une baguette carrée d'un point à l'autre. */
	private static void rod(PoseStack.Pose pose, VertexConsumer buffer, Vec3 from, Vec3 to, Vec3 side, Vec3 up, float half, int color) {
		Vec3[] corners = {side.add(up), side.subtract(up), side.add(up).reverse(), up.subtract(side)};
		for (int i = 0; i < corners.length; i++) {
			Vec3 a = corners[i].scale(half);
			Vec3 b = corners[(i + 1) % corners.length].scale(half);
			vertex(pose, buffer, from.add(a), color);
			vertex(pose, buffer, from.add(b), color);
			vertex(pose, buffer, to.add(b), color);
			vertex(pose, buffer, to.add(a), color);
		}
	}

	private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, Vec3 at, int color) {
		Vector3f point = at.toVector3f();
		buffer.addVertex(pose, point.x, point.y, point.z).setColor(color).setUv(U, V).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0.0F, 1.0F, 0.0F);
	}

	/** Le trajet du faisceau, à une distance donnée de son départ. */
	private record Path(LifeBeam.Shape beam, Vec3 front, Vec3 side, Vec3 up, float length) {
		Vec3 center(float distance) {
			return beam.start().add(front.scale(distance));
		}

		/** Les brins se referment sur le cœur aux deux bouts. */
		Vec3 strand(float distance, float shift) {
			float angle = (distance * TURNS_PER_BLOCK - beam.time() / SPIN_TICKS + shift) * Mth.TWO_PI;
			float radius = RADIUS * beam.width() * Math.min(1.0F, 2.0F * Math.min(distance, length - distance) + 0.1F);
			return center(distance).add(side.scale(Mth.cos(angle) * radius)).add(up.scale(Mth.sin(angle) * radius));
		}
	}
}
