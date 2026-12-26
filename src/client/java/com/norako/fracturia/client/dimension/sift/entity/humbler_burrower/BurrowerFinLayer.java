package com.norako.fracturia.client.dimension.sift.entity.humbler_burrower;

import com.geckolib.cache.model.GeoBone;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.PerBoneRender;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.norako.fracturia.dimension.sift.entity.humbler_burrower.HumblerBurrower;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import org.joml.Vector3f;

import java.util.List;
import java.util.function.BiConsumer;

/**
 * Les nageoires, les griffes et la queue du Humbler Burrower, qui n'ont pas d'épaisseur. Le modèle n'a que leurs os :
 * on les dessine ici pour que leurs deux côtés reçoivent la même lumière.
 */
final class BurrowerFinLayer<R extends EntityRenderState & GeoRenderState> extends GeoRenderLayer<HumblerBurrower, Void, R> {
	private static final float TEXTURE_SIZE = 128.0F;

	private enum Plane {
		/** Dressé dans le sens de la marche. */
		SIDE,
		/** Dressé face à l'avant. */
		FRONT,
		/** Couché. */
		FLAT
	}

	/**
	 * Un morceau plat, en pixels depuis son os : x vers la gauche, y vers le bas, z vers l'arrière.
	 *
	 * @param width, height ses mesures sur la texture
	 * @param u, v          sa place sur la texture
	 */
	private record Fin(String bone, Plane plane, float x, float y, float z, float width, float height, float u, float v, boolean mirrored) {
		/** Un de ses coins, avec s et t de 0 à 1 le long de sa largeur et de sa hauteur. */
		private Vector3f corner(int s, int t) {
			float along = s * width;
			float down = t * height;
			Vector3f corner = switch (plane) {
				case SIDE -> new Vector3f(x, y + down, z + along);
				case FRONT -> new Vector3f(x + along, y + down, z);
				case FLAT -> new Vector3f(x + along, y, z + down);
			};
			return corner.mul(-1.0F / 16.0F, -1.0F / 16.0F, 1.0F / 16.0F);
		}
	}

	private static final List<Fin> FINS = List.of(
		new Fin("fin", Plane.SIDE, 0.0F, -19.0F, -4.0F, 14.0F, 19.0F, 0.0F, 74.0F, false),
		new Fin("right_crest", Plane.SIDE, 0.0F, -4.0F, -10.0F, 19.0F, 4.0F, 16.0F, 74.0F, false),
		new Fin("left_crest", Plane.SIDE, 0.0F, -4.0F, -10.0F, 19.0F, 4.0F, 16.0F, 74.0F, false),
		new Fin("head_fin", Plane.SIDE, 0.0F, -5.0F, -2.5F, 5.0F, 5.0F, 30.0F, 79.0F, false),
		new Fin("rump_fin", Plane.SIDE, 0.0F, -5.0F, 0.0F, 12.0F, 5.0F, 16.0F, 79.0F, false),
		new Fin("tail_spikes", Plane.SIDE, 0.0F, -7.0F, 0.0F, 13.0F, 7.0F, 16.0F, 85.0F, false),
		new Fin("tail", Plane.FLAT, -7.0F, 0.0F, 0.0F, 14.0F, 20.0F, 78.0F, 40.0F, false),
		new Fin("right_claws", Plane.FRONT, -6.0F, -0.2F, 0.0F, 12.0F, 9.0F, 30.0F, 53.0F, false),
		new Fin("left_claws", Plane.FRONT, -6.0F, -0.2F, 0.0F, 12.0F, 9.0F, 30.0F, 53.0F, false),
		new Fin("right_front_flipper", Plane.FLAT, -5.0F, 0.0F, -2.0F, 5.0F, 4.0F, 92.0F, 40.0F, true),
		new Fin("right_back_flipper", Plane.FLAT, -5.0F, 0.0F, -2.0F, 5.0F, 4.0F, 92.0F, 40.0F, true),
		new Fin("left_front_flipper", Plane.FLAT, 0.0F, 0.0F, -2.0F, 5.0F, 4.0F, 92.0F, 40.0F, false),
		new Fin("left_back_flipper", Plane.FLAT, 0.0F, 0.0F, -2.0F, 5.0F, 4.0F, 92.0F, 40.0F, false));

	BurrowerFinLayer(HumblerBurrowerRenderer<R> renderer) {
		super(renderer);
	}

	@Override
	public void addPerBoneRender(RenderPassInfo<R> pass, BiConsumer<GeoBone, PerBoneRender<R>> consumer) {
		if (pass.willRender()) {
			for (Fin fin : FINS) {
				if (HumblerBurrowerRenderer.isHidden(pass.renderState(), fin.bone)) {
					continue;
				}
				pass.model().getBone(fin.bone).ifPresent(bone -> consumer.accept(bone, (posed, unused, collector) -> submit(posed, collector, fin)));
			}
		}
	}

	private void submit(RenderPassInfo<R> pass, SubmitNodeCollector collector, Fin fin) {
		// Une normale qui pointe toujours vers le ciel, quelle que soit la pose
		Vector3f up = pass.getModelRenderMatrixPose().transformNormal(0.0F, 1.0F, 0.0F, new Vector3f());
		int light = pass.packedLight();
		int overlay = pass.packedOverlay();
		int color = pass.renderColor();
		RenderType type = RenderTypes.entityCutoutCull(getTextureResource(pass.renderState()));
		collector.submitCustomGeometry(pass.poseStack(), type, (pose, buffer) -> {
			Corners corners = new Corners(pose, buffer, fin, up, light, overlay, color);
			corners.add(0, 0).add(1, 0).add(1, 1).add(0, 1);
			corners.add(0, 1).add(1, 1).add(1, 0).add(0, 0);
		});
	}

	private record Corners(PoseStack.Pose pose, VertexConsumer buffer, Fin fin, Vector3f up, int light, int overlay, int color) {
		private Corners add(int s, int t) {
			Vector3f at = fin.corner(s, t);
			int across = fin.mirrored ? 1 - s : s;
			buffer.addVertex(pose, at.x, at.y, at.z)
				.setColor(color)
				.setUv((fin.u + across * fin.width) / TEXTURE_SIZE, (fin.v + t * fin.height) / TEXTURE_SIZE)
				.setOverlay(overlay).setLight(light)
				.setNormal(up.x, up.y, up.z);
			return this;
		}
	}
}
