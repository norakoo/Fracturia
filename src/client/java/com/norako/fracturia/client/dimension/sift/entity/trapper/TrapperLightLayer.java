package com.norako.fracturia.client.dimension.sift.entity.trapper;

import com.geckolib.cache.model.GeoBone;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.PerBoneRender;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.norako.fracturia.client.dimension.sift.entity.harmonizer.LightShapes;
import com.norako.fracturia.dimension.sift.entity.trapper.Trapper;
import com.norako.fracturia.dimension.sift.entity.trapper.TrapperAction;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BiConsumer;

/**
 * Les lumières du Trapper : la magie qu'il ramasse dans ses griffes, l'onde de son invocation, la traînée de ses coups
 * et les étoiles qui tournent autour de sa tête quand il est étourdi.
 */
final class TrapperLightLayer<R extends EntityRenderState & GeoRenderState> extends GeoRenderLayer<Trapper, Void, R> {
	private static final DataTicket<Moment> MOMENT = DataTicket.create("fracturia_trapper_moment", Moment.class);
	private static final float PIXEL = 1.0F / 16.0F;

	/** Bouts des griffes sous leur os, en pixels. */
	private static final float[] CLAWS = {-3.0F, 0.0F, 3.0F};
	private static final float CLAW_LENGTH = 4.0F;

	/** Temps des animations, en ticks : la magie grandit, puis part d'un coup. */
	private static final float GATHER_START = 4.0F;
	private static final float GATHER_END = 12.0F;
	private static final float RELEASE = 14.4F;
	private static final float WAVE = 10.0F;
	private static final float WAVE_RADIUS = 3.6F;
	private static final int MOTES = 7;
	/** Quand chaque main frappe : début et fin. */
	private static final float LEFT_START = 4.0F;
	private static final float LEFT_END = 7.4F;
	private static final float RIGHT_START = 9.6F;
	private static final float RIGHT_END = 13.0F;
	private static final float TRAIL_FADE = 2.8F;

	private static final Vector3f EAST = new Vector3f(1.0F, 0.0F, 0.0F);
	private static final Vector3f NORTH = new Vector3f(0.0F, 0.0F, -1.0F);
	private static final int[] MOTE_COLORS = {TrapperColors.PINK, TrapperColors.MINT, TrapperColors.PALE};

	/** Où il en est, pour cette image. */
	private record Moment(TrapperAction action, float time, float age, ClawTrail left, ClawTrail right) {
	}

	private record Trails(ClawTrail left, ClawTrail right) {
	}

	private final Map<Trapper, Trails> trails = new WeakHashMap<>();

	TrapperLightLayer(TrapperRenderer<R> renderer) {
		super(renderer);
	}

	@Override
	public void addRenderData(Trapper trapper, Void unused, R state, float partialTick) {
		Trails own = trails.computeIfAbsent(trapper, key -> new Trails(new ClawTrail(), new ClawTrail()));
		state.addGeckolibData(MOMENT, new Moment(trapper.action(), trapper.actionTime(partialTick), trapper.tickCount + partialTick, own.left, own.right));
	}

	@Override
	public void addPerBoneRender(RenderPassInfo<R> pass, BiConsumer<GeoBone, PerBoneRender<R>> consumer) {
		Moment moment = pass.renderState().getGeckolibData(MOMENT);
		if (moment == null || !pass.willRender()) {
			return;
		}
		float time = moment.time;
		switch (moment.action) {
			case SNARE_ATTACK -> {
				float power = smooth(time, GATHER_START, GATHER_END) * (1.0F - smooth(time, RELEASE, RELEASE + 1.0F));
				if (power > 0.0F) {
					on(pass, consumer, "left_claws", (light, bone) -> gather(light, bone, time, power, 0));
					on(pass, consumer, "right_claws", (light, bone) -> gather(light, bone, time, power, MOTES));
				}
				float wave = (time - RELEASE) / WAVE;
				if (wave > 0.0F && wave < 1.0F) {
					on(pass, consumer, "root", (light, bone) -> wave(light, wave));
				}
			}
			case SWIPE_ESCAPE -> {
				trail(pass, consumer, "left_claws", moment.left, time, LEFT_START, LEFT_END);
				trail(pass, consumer, "right_claws", moment.right, time, RIGHT_START, RIGHT_END);
			}
			case STUN -> on(pass, consumer, "head", (light, bone) -> stars(light, bone, moment.age));
			default -> {
			}
		}
	}

	private interface Drawing {
		/** @param bone passe d'un point de l'os, en blocs, au même point du modèle entier */
		void draw(LightShapes light, Matrix4f bone);
	}

	/** Dessine dans le repère du modèle entier, à l'endroit où l'os se trouve dans cette pose. */
	private static <R extends GeoRenderState> void on(RenderPassInfo<R> pass, BiConsumer<GeoBone, PerBoneRender<R>> consumer, String name, Drawing drawing) {
		pass.model().getBone(name).ifPresent(found -> consumer.accept(found, (posed, unused, collector) -> {
			Matrix4f bone = new Matrix4f(posed.getModelRenderMatrixState()).invert().mul(posed.poseStack().last().pose());
			LightShapes light = new LightShapes();
			drawing.draw(light, bone);
			posed.poseStack().pushPose();
			posed.poseStack().last().set(posed.getModelRenderMatrixPose());
			light.submit(posed.poseStack(), collector.order(1));
			posed.poseStack().popPose();
		}));
	}

	private static Vector3f tip(Matrix4f bone, float x) {
		return bone.transformPosition(x * PIXEL, -CLAW_LENGTH * PIXEL, 0.0F, new Vector3f());
	}

	private static void gather(LightShapes light, Matrix4f bone, float time, float power, int seed) {
		Vector3f hand = tip(bone, 0.0F);
		light.ball(hand, (3.0F + 4.0F * power) * PIXEL * 1.4F, TrapperColors.VIVID, 0.7F * power);
		light.cube(true, hand, 2.6F * power * PIXEL, time * 0.3F, TrapperColors.WHITE, 0.8F * power);
		for (int i = 0; i < MOTES; i++) {
			// Des éclats qui se resserrent sur ses griffes, chacun à son rythme
			float way = Mth.frac(time * 0.11F + (i + seed) * 0.37F);
			float angle = (i + seed) * 2.4F;
			float away = 1.25F * (1.0F - way);
			Vector3f at = new Vector3f(Mth.cos(angle) * away, Mth.sin(angle * 1.7F) * away, Mth.sin(angle) * away).add(hand);
			light.cube(true, at, 1.8F * way * power * PIXEL, angle, MOTE_COLORS[i % MOTE_COLORS.length], 1.0F);
		}
	}

	private static void wave(LightShapes light, float wave) {
		float left = 1.0F - wave;
		float radius = WAVE_RADIUS * (1.0F - (float) Math.exp(-wave * 3.1F));
		light.ring(new Vector3f(0.0F, 0.02F, 0.0F), EAST, NORTH, radius, 0.12F * left, 0.14F, 36, 0.0F, TrapperColors.VIVID, left);
	}

	private static <R extends GeoRenderState> void trail(RenderPassInfo<R> pass, BiConsumer<GeoBone, PerBoneRender<R>> consumer, String name, ClawTrail trail, float time, float start, float end) {
		if (time < start || time > end + TRAIL_FADE) {
			return;
		}
		on(pass, consumer, name, (light, bone) -> {
			if (time <= end) {
				Vector3f[] tips = new Vector3f[CLAWS.length];
				for (int i = 0; i < tips.length; i++) {
					tips[i] = tip(bone, CLAWS[i]);
				}
				trail.record(time, tips);
			}
			trail.draw(light, time);
		});
	}

	private static void stars(LightShapes light, Matrix4f bone, float age) {
		Vector3f crown = bone.transformPosition(0.0F, 12.5F * PIXEL, 0.0F, new Vector3f());
		for (int i = 0; i < 4; i++) {
			float angle = age * 0.31F + i * Mth.HALF_PI;
			Vector3f at = new Vector3f(Mth.cos(angle) * 0.8F, 0.09F * Mth.sin(2.0F * angle), Mth.sin(angle) * 0.75F).add(crown);
			light.cube(false, at, 0.12F, Mth.HALF_PI / 2.0F, i % 2 == 0 ? TrapperColors.PALE : TrapperColors.GOLD, 1.0F);
		}
	}

	private static float smooth(float value, float from, float to) {
		return (float) Mth.smoothstep(Mth.clamp((value - from) / (to - from), 0.0F, 1.0F));
	}
}
