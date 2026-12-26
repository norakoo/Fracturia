package com.norako.fracturia.client.dimension.sift.entity.humbler_nymph;

import com.geckolib.cache.model.GeoBone;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.PerBoneRender;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.norako.fracturia.dimension.sift.entity.humbler_nymph.HumblerNymph;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.function.BiConsumer;

/** Un arc de lumière derrière chaque lame du Humbler Nymph, tant qu'il tourne vite. */
final class BladeTrailLayer<R extends EntityRenderState & GeoRenderState> extends GeoRenderLayer<HumblerNymph, Void, R> {
	private static final DataTicket<Float> TRAIL = DataTicket.create("fracturia_humbler_nymph_trail", Float.class);
	private static final float PIXEL = 1.0F / 16.0F;

	/** Le tranchant de la lame, en pixels depuis le bout du bras : sa hauteur, et ses deux bouts d'avant en arrière. */
	private static final float EDGE_HEIGHT = -13.0F;
	private static final float EDGE_FRONT = -7.0F;
	private static final float EDGE_BACK = 17.0F;

	/** Ce que la lame vient de balayer, en radians. */
	private static final float SWEEP = 120.0F * Mth.DEG_TO_RAD;
	private static final int STEPS = 24;
	private static final int BANDS = 4;
	/** Bords de l'arc, par rapport à la distance entre le corps et le bout de la lame. */
	private static final float INNER = 0.62F;
	private static final float OUTER = 1.02F;
	private static final int OLD = 0xBE82F0;
	private static final int FRESH = 0xAAF0FF;
	private static final float ALPHA = 1.0F;
	private static final float FADE = 1.4F;

	BladeTrailLayer(HumblerNymphRenderer<R> renderer) {
		super(renderer);
	}

	@Override
	public void addRenderData(HumblerNymph nymph, Void unused, R state, float partialTick) {
		state.addGeckolibData(TRAIL, nymph.trail(partialTick));
	}

	@Override
	public void addPerBoneRender(RenderPassInfo<R> pass, BiConsumer<GeoBone, PerBoneRender<R>> consumer) {
		float strength = pass.renderState().getOrDefaultGeckolibData(TRAIL, 0.0F);
		if (strength > 0.0F) {
			PerBoneRender<R> trail = (posed, blade, collector) -> submitTrail(posed, collector, strength);
			pass.model().getBone("right_blade").ifPresent(blade -> consumer.accept(blade, trail));
			pass.model().getBone("left_blade").ifPresent(blade -> consumer.accept(blade, trail));
		}
	}

	/** On relève où est la lame autour du corps, puis on revient sur ses pas. */
	private static <R extends GeoRenderState> void submitTrail(RenderPassInfo<R> pass, SubmitNodeCollector collector, float strength) {
		Matrix4f toModel = new Matrix4f(pass.getModelRenderMatrixState()).invert().mul(pass.poseStack().last().pose());
		Vector3f front = toModel.transformPosition(0.0F, EDGE_HEIGHT * PIXEL, EDGE_FRONT * PIXEL, new Vector3f());
		Vector3f back = toModel.transformPosition(0.0F, EDGE_HEIGHT * PIXEL, EDGE_BACK * PIXEL, new Vector3f());

		float reach = Mth.sqrt(front.x * front.x + front.z * front.z);
		float frontAngle = (float) Mth.atan2(front.z, front.x);
		float backAngle = (float) Mth.atan2(back.z, back.x);
		// Il tourne vers les angles décroissants : le bout de la lame qui passe en dernier a le plus grand
		float start = Mth.sin(frontAngle - backAngle) > 0.0F ? frontAngle : backAngle;
		float height = (front.y + back.y) / 2.0F;

		pass.poseStack().pushPose();
		pass.poseStack().last().set(pass.getModelRenderMatrixPose());
		collector.order(1).submitCustomGeometry(pass.poseStack(), RenderTypes.lightning(), (pose, buffer) -> {
			for (int band = 0; band < BANDS; band++) {
				for (int step = 0; step < STEPS; step++) {
					new Patch(pose, buffer, reach, start, SWEEP * strength, height, strength).draw(band, step);
				}
			}
		});
		pass.poseStack().popPose();
	}

	/**
	 * Un petit morceau de l'arc, visible des deux côtés. La couleur et la force changent en douceur d'un coin à l'autre.
	 *
	 * @param start angle du bord arrière de la lame
	 * @param sweep angle balayé, compté à partir d'elle
	 */
	private record Patch(PoseStack.Pose pose, VertexConsumer buffer, float reach, float start, float sweep, float height, float strength) {
		private void draw(int band, int step) {
			corner(band, step);
			corner(band + 1, step);
			corner(band + 1, step + 1);
			corner(band, step + 1);

			corner(band, step + 1);
			corner(band + 1, step + 1);
			corner(band + 1, step);
			corner(band, step);
		}

		private void corner(int band, int step) {
			float edge = (float) band / BANDS;
			float fresh = 1.0F - (float) step / STEPS;
			float angle = start + sweep * (1.0F - fresh);
			float distance = reach * Mth.lerp(edge, INNER, OUTER);
			float alpha = ALPHA * strength * (float) Math.pow(fresh, FADE) * edge;
			buffer.addVertex(pose, Mth.cos(angle) * distance, height, Mth.sin(angle) * distance)
				.setColor(ARGB.color(alpha, ARGB.srgbLerp(fresh * edge, OLD, FRESH)));
		}
	}
}
