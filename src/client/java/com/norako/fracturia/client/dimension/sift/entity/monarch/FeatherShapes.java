package com.norako.fracturia.client.dimension.sift.entity.monarch;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.norako.fracturia.Fracturia;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** Des plumes du Monarch détachées de lui, qui brillent dans le noir. */
final class FeatherShapes {
	private static final RenderType TEXTURE = RenderTypes.entityCutoutCull(Fracturia.id("textures/entity/sift/monarch/monarch.png"));
	private static final float SIZE = 128.0F;
	private static final float U = 72.0F;
	private static final float V = 64.0F;
	private static final float WIDTH = 5.0F;
	private static final float HEIGHT = 19.0F;

	private record Feather(Vector3f center, Vector3f across, Vector3f up) {
	}

	private final List<Feather> feathers = new ArrayList<>();

	/**
	 * @param tip   vers où pointe la plume
	 * @param spin  tour sur elle-même, en radians
	 * @param scale 1 pour une plume d'un peu plus d'un bloc
	 */
	void add(Vector3f center, Vector3f tip, float spin, float scale) {
		if (scale <= 0.02F) {
			return;
		}
		Vector3f up = new Vector3f(tip).normalize();
		Quaternionf turn = new Quaternionf().rotationTo(new Vector3f(0.0F, 1.0F, 0.0F), up).rotateY(spin);
		Vector3f across = turn.transform(new Vector3f(WIDTH / 32.0F * scale, 0.0F, 0.0F));
		feathers.add(new Feather(new Vector3f(center), across, up.mul(HEIGHT / 32.0F * scale)));
	}

	void submit(PoseStack poseStack, OrderedSubmitNodeCollector collector) {
		if (!feathers.isEmpty()) {
			collector.submitCustomGeometry(poseStack, TEXTURE, (pose, buffer) -> feathers.forEach(feather -> draw(feather, pose, buffer)));
		}
	}

	/** Ses deux côtés, pour qu'on la voie de partout. */
	private static void draw(Feather feather, PoseStack.Pose pose, VertexConsumer buffer) {
		for (int side = -1; side <= 1; side += 2) {
			corner(feather, pose, buffer, -side, 1);
			corner(feather, pose, buffer, -side, -1);
			corner(feather, pose, buffer, side, -1);
			corner(feather, pose, buffer, side, 1);
		}
	}

	private static void corner(Feather feather, PoseStack.Pose pose, VertexConsumer buffer, int east, int top) {
		Vector3f at = new Vector3f(feather.across).mul(east).add(new Vector3f(feather.up).mul(top)).add(feather.center);
		buffer.addVertex(pose, at.x, at.y, at.z)
			.setColor(-1)
			.setUv((U + (east > 0 ? WIDTH : 0.0F)) / SIZE, (V + (top > 0 ? 0.0F : HEIGHT)) / SIZE)
			.setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT)
			.setNormal(pose, 0.0F, 1.0F, 0.0F);
	}
}
