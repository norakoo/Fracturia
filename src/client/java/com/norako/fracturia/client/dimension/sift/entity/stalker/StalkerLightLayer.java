package com.norako.fracturia.client.dimension.sift.entity.stalker;

import com.geckolib.cache.model.GeoBone;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.PerBoneRender;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.norako.fracturia.client.dimension.sift.entity.harmonizer.LightShapes;
import com.norako.fracturia.client.dimension.sift.entity.scavenger.ModelLights;
import com.norako.fracturia.client.dimension.sift.entity.trapper.ClawTrail;
import com.norako.fracturia.dimension.sift.entity.stalker.Stalker;
import com.norako.fracturia.dimension.sift.entity.stalker.StalkerAction;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BiConsumer;

/**
 * Les lumières du Stalker : la traînée de ses griffes, les âmes qui s'y amassent avant son Dash, et les étoiles qui tournent
 * autour de sa tête quand il est étourdi. Les temps sont ceux des animations, en ticks.
 */
final class StalkerLightLayer<R extends EntityRenderState & GeoRenderState> extends GeoRenderLayer<Stalker, Void, R> {
	private static final DataTicket<Moment> MOMENT = DataTicket.create("fracturia_stalker_moment", Moment.class);
	private static final float PIXEL = 1.0F / 16.0F;
	private static final String LEFT = "left_claw_";
	private static final String RIGHT = "right_claw_";

	/** Quand une main fend l'air : début et fin. */
	private record Swing(float start, float end) {
		private boolean covers(float time) {
			return time >= start && time <= end + TRAIL_FADE;
		}
	}

	private static final float TRAIL_FADE = 2.8F;
	private static final Swing FIRST_SLASH = new Swing(4.8F, 8.8F);
	private static final Swing SECOND_SLASH = new Swing(11.2F, 15.2F);
	private static final Swing SPIN = new Swing(19.5F, 29.5F);
	private static final Swing LUNGE = new Swing(33.8F, 38.0F);
	private static final Swing DASH = new Swing(10.6F, 18.0F);

	private static final float GATHER_START = 3.0F;
	private static final float GATHER_END = 9.0F;
	private static final float RELEASE = 10.0F;
	private static final int MOTES = 7;
	private static final float MOTE_DISTANCE = 1.05F;
	private static final int[] MOTE_COLORS = {StalkerColors.PALE, StalkerColors.CYAN, StalkerColors.SPECTRAL};

	private record Moment(StalkerAction action, float time, float age, Map<String, ClawTrail> trails) {
	}

	/** La traînée de chaque griffe, qu'on retient d'une image à l'autre. */
	private final Map<Stalker, Map<String, ClawTrail>> trails = new WeakHashMap<>();

	StalkerLightLayer(StalkerRenderer<R> renderer) {
		super(renderer);
	}

	@Override
	public void addRenderData(Stalker stalker, Void unused, R state, float partialTick) {
		state.addGeckolibData(MOMENT, new Moment(stalker.action(), stalker.actionTime(partialTick), stalker.tickCount + partialTick,
			trails.computeIfAbsent(stalker, key -> new HashMap<>())));
	}

	@Override
	public void addPerBoneRender(RenderPassInfo<R> pass, BiConsumer<GeoBone, PerBoneRender<R>> consumer) {
		Moment moment = pass.renderState().getGeckolibData(MOMENT);
		if (moment == null || !pass.willRender()) {
			return;
		}
		switch (moment.action) {
			case COMBO -> {
				trail(pass, consumer, moment, LEFT, FIRST_SLASH);
				trail(pass, consumer, moment, RIGHT, SECOND_SLASH);
				trail(pass, consumer, moment, LEFT, SPIN);
				trail(pass, consumer, moment, RIGHT, SPIN);
				trail(pass, consumer, moment, LEFT, LUNGE);
				trail(pass, consumer, moment, RIGHT, LUNGE);
			}
			case DASH -> {
				float power = smooth(moment.time, GATHER_START, GATHER_END) * (1.0F - smooth(moment.time, RELEASE, RELEASE + 1.0F));
				if (power > 0.0F) {
					ModelLights.on(pass, consumer, LEFT + 1, (light, halo, bone) -> gather(light, halo, bone, moment.time, power, 0));
					ModelLights.on(pass, consumer, RIGHT + 1, (light, halo, bone) -> gather(light, halo, bone, moment.time, power, MOTES));
				}
				trail(pass, consumer, moment, LEFT, DASH);
				trail(pass, consumer, moment, RIGHT, DASH);
			}
			case STUN -> ModelLights.on(pass, consumer, "head", (light, halo, bone) -> stars(light, bone, moment.age));
			case NONE -> {
			}
		}
	}

	private static <R extends GeoRenderState> void trail(RenderPassInfo<R> pass, BiConsumer<GeoBone, PerBoneRender<R>> consumer, Moment moment, String hand, Swing swing) {
		if (!swing.covers(moment.time)) {
			return;
		}
		for (int i = 0; i < StalkerRenderer.CLAWS; i++) {
			ClawTrail trail = moment.trails.computeIfAbsent(hand + i, key -> new ClawTrail(StalkerColors.CYAN, StalkerColors.MINT));
			ModelLights.on(pass, consumer, hand + i, (light, halo, bone) -> {
				if (moment.time <= swing.end) {
					trail.record(moment.time, new Vector3f[]{along(bone, 0.95F)});
				}
				trail.draw(light, moment.time);
			});
		}
	}

	/** Un point de la griffe, de 0 à son os à 1 à sa pointe. */
	private static Vector3f along(Matrix4f bone, float share) {
		return bone.transformPosition(0.0F, -share * StalkerRenderer.CLAW_LENGTH * PIXEL, 0.0F, new Vector3f());
	}

	/** Des âmes se resserrent sur ses griffes, chacune à son rythme. */
	private static void gather(LightShapes light, LightShapes halo, Matrix4f bone, float time, float power, int seed) {
		Vector3f hand = along(bone, 0.8F);
		halo.ball(hand, (4.0F + 3.0F * power) * PIXEL, StalkerColors.SPECTRAL, 0.6F * power);
		for (int i = 0; i < MOTES; i++) {
			float way = Mth.frac(time * 0.12F + (i + seed) * 0.37F);
			float angle = (i + seed) * 2.4F;
			float away = MOTE_DISTANCE * (1.0F - way);
			Vector3f at = new Vector3f(Mth.cos(angle) * away, Mth.sin(angle * 1.7F) * away, Mth.sin(angle) * away).add(hand);
			light.cube(false, at, 1.8F * way * power * PIXEL, angle, MOTE_COLORS[i % MOTE_COLORS.length], 1.0F);
		}
	}

	private static void stars(LightShapes light, Matrix4f bone, float age) {
		Vector3f crown = bone.transformPosition(0.0F, 11.0F * PIXEL, 0.0F, new Vector3f());
		for (int i = 0; i < 4; i++) {
			float angle = age * 0.31F + i * Mth.HALF_PI;
			Vector3f at = new Vector3f(Mth.cos(angle) * 0.88F, 0.09F * Mth.sin(2.0F * angle), Mth.sin(angle) * 0.82F).add(crown);
			light.cube(false, at, 0.14F, Mth.HALF_PI / 2.0F, i % 2 == 0 ? StalkerColors.MINT : StalkerColors.GOLD, 1.0F);
		}
	}

	private static float smooth(float value, float from, float to) {
		return (float) Mth.smoothstep(Mth.clamp((value - from) / (to - from), 0.0F, 1.0F));
	}
}
