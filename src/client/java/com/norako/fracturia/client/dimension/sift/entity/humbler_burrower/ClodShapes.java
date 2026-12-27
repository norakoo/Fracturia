package com.norako.fracturia.client.dimension.sift.entity.humbler_burrower;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.norako.fracturia.dimension.sift.entity.humbler_burrower.BurrowerDirt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** Les mottes de terre d'une image, prêtes à dessiner : des petits cubes avec la texture du sol d'où elles viennent. */
public record ClodShapes(List<Cube> cubes) {
	/** Côté du morceau de texture montré sur chaque face, sur les 16 pixels du bloc. */
	private static final float PIXELS = 5.0F / 16.0F;

	/** Une motte rapetisse tout près des yeux du joueur, pour ne pas lui boucher la vue. */
	private static final float HIDDEN_DISTANCE = 0.7F;
	private static final float FULL_DISTANCE = 2.2F;

	/** @param center son centre, depuis la créature */
	private record Cube(TextureAtlasSprite sprite, Vector3f center, float size, float turn) {
	}

	public static ClodShapes of(List<BurrowerDirt.Clod> clods, Vec3 origin, float partialTick) {
		BlockStateModelSet models = Minecraft.getInstance().getModelManager().getBlockStateModelSet();
		List<Cube> cubes = new ArrayList<>();
		for (BurrowerDirt.Clod clod : clods) {
			float size = clod.size(partialTick);
			if (size > 0.01F) {
				cubes.add(new Cube(models.getParticleMaterial(clod.block()).sprite(),
					clod.position(partialTick).subtract(origin).toVector3f(), size, clod.turn(partialTick)));
			}
		}
		return new ClodShapes(cubes);
	}

	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, Vector3f eye) {
		if (!cubes.isEmpty()) {
			collector.submitCustomGeometry(poseStack, RenderTypes.entityCutoutCull(TextureAtlas.LOCATION_BLOCKS), (pose, buffer) -> {
				for (Cube cube : cubes) {
					draw(cube, pose, buffer, light, cube.size * Mth.clamp((cube.center.distance(eye) - HIDDEN_DISTANCE) / (FULL_DISTANCE - HIDDEN_DISTANCE), 0.0F, 1.0F));
				}
			});
		}
	}

	private static void draw(Cube cube, PoseStack.Pose pose, VertexConsumer buffer, int light, float size) {
		Matrix3f turn = new Matrix3f().rotateXYZ(cube.turn, cube.turn * 1.7F, cube.turn * 0.6F);
		for (int axis = 0; axis < 3; axis++) {
			Vector3f normal = turn.getColumn(axis, new Vector3f());
			Vector3f across = turn.getColumn((axis + 1) % 3, new Vector3f());
			Vector3f over = turn.getColumn((axis + 2) % 3, new Vector3f());
			face(cube, size, normal, across, over, pose, buffer, light);
			face(cube, size, normal.negate(new Vector3f()), over, across, pose, buffer, light);
		}
	}

	private static void face(Cube cube, float size, Vector3f normal, Vector3f across, Vector3f over, PoseStack.Pose pose, VertexConsumer buffer, int light) {
		for (int corner = 0; corner < 4; corner++) {
			int s = corner == 1 || corner == 2 ? 1 : 0;
			int t = corner >= 2 ? 1 : 0;
			Vector3f at = new Vector3f(normal).add(new Vector3f(across).mul(2 * s - 1)).add(new Vector3f(over).mul(2 * t - 1)).mul(size / 2.0F).add(cube.center);
			buffer.addVertex(pose, at.x, at.y, at.z)
				.setColor(-1)
				.setUv(cube.sprite.getU(0.3F + s * PIXELS), cube.sprite.getV(0.3F + t * PIXELS))
				.setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(light)
				.setNormal(pose, normal.x, normal.y, normal.z);
		}
	}
}
