package com.norako.fracturia.client.dimension.sift.entity.monarch;

import com.geckolib.cache.model.GeoBone;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.PerBoneRender;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.norako.fracturia.client.dimension.sift.entity.harmonizer.LightShapes;
import com.norako.fracturia.client.dimension.sift.entity.scavenger.ModelLights;
import com.norako.fracturia.client.dimension.sift.entity.trapper.ClawTrail;
import com.norako.fracturia.dimension.sift.entity.monarch.MonarchAction;
import com.norako.fracturia.dimension.sift.entity.monarch.MonarchBody;
import com.norako.fracturia.dimension.sift.entity.monarch.MonarchEcho;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BiConsumer;

/**
 * Les lumières que le Monarch porte sur lui : la fente de ses yeux, le sillage de ses plumes, la magie qui s'y amasse avant une attaque,
 * sa couronne quand il arrive et les étoiles quand il est étourdi. Les temps sont ceux des animations, en ticks.
 */
final class MonarchLightLayer<T extends MonarchBody, R extends EntityRenderState & GeoRenderState> extends GeoRenderLayer<T, Void, R> {
	private static final DataTicket<Moment> MOMENT = DataTicket.create("fracturia_monarch_moment", Moment.class);
	private static final float PIXEL = 1.0F / 16.0F;
	private static final String LEFT = "left_feather_";
	private static final String RIGHT = "right_feather_";
	private static final int FEATHERS = 3;
	private static final float TRAIL_SIZE = 1.9F;

	/** Quand ses plumes fendent l'air : début et fin. */
	private record Swing(float start, float end) {
		private boolean covers(float time) {
			return time >= start && time <= end + 2.8F;
		}
	}

	private static final Swing[] SPAWN = {new Swing(42.0F, 46.0F), new Swing(49.5F, 54.5F)};
	private static final Swing[] HEEL_STOMP = {new Swing(14.0F, 23.6F)};
	private static final Swing[] DASH_STRIKE = {new Swing(20.0F, 30.5F)};
	private static final Swing[] HOVER_LOOP = {new Swing(20.6F, 40.0F)};
	private static final Swing[] CALAMITY_COMBO = {new Swing(19.2F, 23.0F), new Swing(34.8F, 47.4F), new Swing(54.6F, 58.6F)};

	private static final int MOTES = 9;
	private static final float MOTE_DISTANCE = 1.6F;
	private static final int[] MOTE_COLORS = {MonarchColors.PALE, MonarchColors.MINT, MonarchColors.CYAN};

	private static final float CROWN = 44.4F;
	private static final float CROWN_END = 61.0F;
	private static final float CROWN_GONE = 74.0F;
	private static final float CROWN_RADIUS = 0.95F;

	/** Ses yeux s'éteignent à cet instant de sa mort. */
	private static final float BURST = 67.0F;
	/** Ceux de son reflet, plus tôt : il s'efface avant lui. */
	private static final float ECHO_GONE = 40.0F;

	private record Moment(MonarchAction action, float time, float lightsOut, float age, Map<String, ClawTrail> trails) {
	}

	/** Le sillage de chaque plume, qu'on retient d'une image à l'autre. */
	private final Map<T, Map<String, ClawTrail>> trails = new WeakHashMap<>();

	MonarchLightLayer(MonarchRenderer<T, R> renderer) {
		super(renderer);
	}

	@Override
	public void addRenderData(T monarch, Void unused, R state, float partialTick) {
		state.addGeckolibData(MOMENT, new Moment(monarch.action(), monarch.actionTime(partialTick), monarch instanceof MonarchEcho ? ECHO_GONE : BURST, monarch.tickCount + partialTick,
			trails.computeIfAbsent(monarch, key -> new HashMap<>())));
	}

	@Override
	public void addPerBoneRender(RenderPassInfo<R> pass, BiConsumer<GeoBone, PerBoneRender<R>> consumer) {
		Moment moment = pass.renderState().getGeckolibData(MOMENT);
		if (moment == null || !pass.willRender()) {
			return;
		}
		if (moment.action != MonarchAction.DEATH || moment.time < moment.lightsOut) {
			ModelLights.on(pass, consumer, "left_eye", MonarchLightLayer::eye);
			ModelLights.on(pass, consumer, "right_eye", MonarchLightLayer::eye);
		}
		switch (moment.action) {
			case SPAWN -> {
				trails(pass, consumer, moment, SPAWN);
				float shown = MonarchEffects.smooth(moment.time, CROWN, CROWN + 3.6F) * (1.0F - MonarchEffects.smooth(moment.time, CROWN_END, CROWN_GONE));
				if (shown > 0.02F) {
					ModelLights.on(pass, consumer, "head_box", (light, halo, bone) -> crown(light, halo, bone, moment.time, shown));
				}
			}
			case HEEL_STOMP -> trails(pass, consumer, moment, HEEL_STOMP);
			case DASH_STRIKE -> {
				gather(pass, consumer, moment, RIGHT, 4.0F, 18.0F);
				trails(pass, consumer, moment, DASH_STRIKE);
			}
			case HOVER_LOOP -> {
				gather(pass, consumer, moment, LEFT, 4.0F, 18.0F);
				trails(pass, consumer, moment, HOVER_LOOP);
			}
			case CALAMITY_COMBO -> {
				gather(pass, consumer, moment, LEFT, 2.0F, 20.0F);
				gather(pass, consumer, moment, RIGHT, 2.0F, 20.0F);
				trails(pass, consumer, moment, CALAMITY_COMBO);
			}
			case STUN -> ModelLights.on(pass, consumer, "head", (light, halo, bone) -> stars(light, bone, moment.age));
			default -> {
			}
		}
	}

	/** La fente lumineuse, qui se plisse avec l'animation, et son halo. */
	private static void eye(LightShapes light, LightShapes halo, Matrix4f bone) {
		Vector3f center = bone.transformPosition(new Vector3f());
		Vector3f wide = bone.transformDirection(2.0F * PIXEL, 0.0F, 0.0F, new Vector3f());
		Vector3f tall = bone.transformDirection(0.0F, 0.5F * PIXEL, 0.0F, new Vector3f());
		Vector3f deep = bone.transformDirection(0.0F, 0.0F, 0.12F * PIXEL, new Vector3f());
		light.box(false, center, wide, tall, deep, MonarchColors.WHITE, 1.0F);
		float open = Math.min(1.5F, tall.length() / (0.5F * PIXEL));
		halo.ball(center, (3.6F + 1.4F * open) * PIXEL, MonarchColors.EYE, 0.15F + 0.35F * open);
	}

	// ---- Plumes

	private static <R extends GeoRenderState> void trails(RenderPassInfo<R> pass, BiConsumer<GeoBone, PerBoneRender<R>> consumer, Moment moment, Swing[] swings) {
		for (Swing swing : swings) {
			if (!swing.covers(moment.time)) {
				continue;
			}
			for (int i = 0; i < FEATHERS; i++) {
				trail(pass, consumer, moment, LEFT + i, swing);
				trail(pass, consumer, moment, RIGHT + i, swing);
			}
			return;
		}
	}

	private static <R extends GeoRenderState> void trail(RenderPassInfo<R> pass, BiConsumer<GeoBone, PerBoneRender<R>> consumer, Moment moment, String feather, Swing swing) {
		ClawTrail trail = moment.trails.computeIfAbsent(feather, key -> new ClawTrail(MonarchColors.GREEN, MonarchColors.PALE, TRAIL_SIZE));
		ModelLights.on(pass, consumer, feather, (light, halo, bone) -> {
			if (moment.time <= swing.end) {
				trail.record(moment.time, new Vector3f[]{along(bone, 0.98F), along(bone, 0.62F)});
			}
			trail.draw(light, moment.time);
		});
	}

	/** Un point de la plume, de 0 à son os à 1 à sa pointe. */
	private static Vector3f along(Matrix4f bone, float share) {
		return bone.transformPosition(0.0F, -share * MonarchRenderer.FEATHER_LENGTH * PIXEL, 0.0F, new Vector3f());
	}

	/** De la magie se resserre sur les plumes du bras qu'il a ramené en arrière. */
	private static <R extends GeoRenderState> void gather(RenderPassInfo<R> pass, BiConsumer<GeoBone, PerBoneRender<R>> consumer, Moment moment, String arm, float start, float release) {
		float power = MonarchEffects.smooth(moment.time, start, start + 8.0F) * (1.0F - MonarchEffects.smooth(moment.time, release, release + 2.0F));
		if (power <= 0.02F) {
			return;
		}
		ModelLights.on(pass, consumer, arm + 1, (light, halo, bone) -> {
			Vector3f hand = along(bone, 0.7F);
			halo.ball(hand, 0.55F * power, MonarchColors.MINT, 0.5F * power);
			for (int i = 0; i < MOTES; i++) {
				float way = Mth.frac(moment.time * 0.11F + i * 0.37F);
				float angle = i * 2.4F;
				float away = MOTE_DISTANCE * (1.0F - way);
				Vector3f at = new Vector3f(Mth.cos(angle) * away, Mth.sin(angle * 1.7F) * away, Mth.sin(angle) * away).add(hand);
				light.cube(false, at, 0.15F * way * power, angle, MOTE_COLORS[i % MOTE_COLORS.length], 1.0F);
			}
		});
	}

	// ---- Tête

	/** Une couronne de lumière tourne au-dessus de ses cornes quand il ouvre ses plumes. */
	private static void crown(LightShapes light, LightShapes halo, Matrix4f bone, float time, float shown) {
		Vector3f center = bone.transformPosition(0.0F, 27.0F * PIXEL, 0.0F, new Vector3f());
		Vector3f east = new Vector3f(1.0F, 0.0F, 0.0F);
		Vector3f north = new Vector3f(0.0F, 0.0F, -1.0F);
		halo.ring(center, east, north, CROWN_RADIUS, 0.08F, 0.09F, 40, 0.0F, MonarchColors.PALE, 0.85F * shown);
		halo.ring(new Vector3f(center).sub(0.0F, 0.1F, 0.0F), east, north, CROWN_RADIUS * 1.23F, 0.04F, 0.05F, 40, 0.0F, MonarchColors.CYAN, 0.45F * shown);
		for (int i = 0; i < 8; i++) {
			float angle = Mth.TWO_PI * i / 8.0F + time * 0.04F;
			float tall = i % 2 == 0 ? 0.47F : 0.28F;
			Vector3f out = new Vector3f(Mth.cos(angle), 0.0F, Mth.sin(angle));
			Vector3f foot = new Vector3f(out).mul(CROWN_RADIUS).add(center);
			Vector3f tip = new Vector3f(out).mul(0.14F).add(0.0F, tall, 0.0F).add(foot);
			halo.rod(true, foot, tip, 0.1F, MonarchColors.PALE, 0.85F * shown);
			light.cube(false, tip.add(0.0F, 0.1F, 0.0F), 0.15F * shown, Mth.HALF_PI / 2.0F, i % 2 == 0 ? MonarchColors.GOLD : MonarchColors.MINT, 1.0F);
		}
	}

	private static void stars(LightShapes light, Matrix4f bone, float age) {
		Vector3f crown = bone.transformPosition(0.0F, 15.0F * PIXEL, 0.0F, new Vector3f());
		for (int i = 0; i < 5; i++) {
			float angle = age * 0.22F + i * Mth.TWO_PI / 5.0F;
			Vector3f at = new Vector3f(Mth.cos(angle) * 1.06F, 0.11F * Mth.sin(2.0F * angle), Mth.sin(angle)).add(crown);
			light.cube(false, at, 0.2F, Mth.HALF_PI / 2.0F, i % 2 == 0 ? MonarchColors.MINT : MonarchColors.GOLD, 1.0F);
		}
	}
}
