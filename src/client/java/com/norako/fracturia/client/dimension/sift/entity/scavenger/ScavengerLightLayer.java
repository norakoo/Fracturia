package com.norako.fracturia.client.dimension.sift.entity.scavenger;

import com.geckolib.cache.model.GeoBone;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.PerBoneRender;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.norako.fracturia.client.dimension.sift.entity.harmonizer.LightShapes;
import com.norako.fracturia.dimension.sift.entity.scavenger.Scavenger;
import com.norako.fracturia.dimension.sift.entity.scavenger.ScavengerAction;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.function.BiConsumer;

/**
 * Les lumières du Scavenger : les âmes qui s'amassent dans ses mains avant qu'il les lance, et les étoiles qui tournent autour
 * de sa tête quand il est étourdi. Les temps sont ceux des animations, en ticks.
 */
final class ScavengerLightLayer<R extends EntityRenderState & GeoRenderState> extends GeoRenderLayer<Scavenger, Void, R> {
	private static final DataTicket<Moment> MOMENT = DataTicket.create("fracturia_scavenger_moment", Moment.class);
	private static final float PIXEL = 1.0F / 16.0F;

	/** Le bout de ses poings, en pixels depuis son épaule. Celui de l'autre main est le même, vu dans un miroir. */
	private static final Vector3f LEFT_FIST = new Vector3f(-5.2F, 0.3F, -4.6F);
	private static final Vector3f RIGHT_FIST = new Vector3f(-4.6F, 0.3F, -5.2F);

	/** Ses mains s'allument peu à peu entre ces deux moments. */
	private static final float LIGHT_UP = 6.0F;
	private static final float LIT = 18.0F;
	private static final int MOTES = 12;
	private static final float MOTE_DISTANCE = 1.5F;
	private static final int[] MOTE_COLORS = {ScavengerColors.MINT, ScavengerColors.CYAN, ScavengerColors.GOLD};

	private record Moment(ScavengerAction action, float time, float age) {
	}

	ScavengerLightLayer(ScavengerRenderer<R> renderer) {
		super(renderer);
	}

	@Override
	public void addRenderData(Scavenger scavenger, Void unused, R state, float partialTick) {
		state.addGeckolibData(MOMENT, new Moment(scavenger.action(), scavenger.actionTime(partialTick), scavenger.tickCount + partialTick));
	}

	@Override
	public void addPerBoneRender(RenderPassInfo<R> pass, BiConsumer<GeoBone, PerBoneRender<R>> consumer) {
		Moment moment = pass.renderState().getGeckolibData(MOMENT);
		if (moment == null || !pass.willRender()) {
			return;
		}
		if (moment.action == ScavengerAction.CAST) {
			if (moment.time < Scavenger.FIRST_SHOT) {
				ModelLights.on(pass, consumer, "left_fist", (light, halo, bone) -> gather(light, halo, fist(bone, LEFT_FIST), moment, Scavenger.FIRST_SHOT, 0));
			}
			if (moment.time < Scavenger.SECOND_SHOT) {
				ModelLights.on(pass, consumer, "right_fist", (light, halo, bone) -> gather(light, halo, fist(bone, RIGHT_FIST), moment, Scavenger.SECOND_SHOT, MOTES));
			}
		} else if (moment.action == ScavengerAction.STUN) {
			ModelLights.on(pass, consumer, "head", (light, halo, bone) -> stars(light, bone, moment.age));
		}
	}

	private static Vector3f fist(Matrix4f bone, Vector3f place) {
		return bone.transformPosition(new Vector3f(place).mul(PIXEL));
	}

	/** Les âmes convergent vers sa main, où l'orbe grossit au milieu des flammes. */
	private static void gather(LightShapes light, LightShapes halo, Vector3f hand, Moment moment, int shot, int seed) {
		float power = smooth(moment.time, LIGHT_UP, LIT);
		SoulFlames.orb(light, halo, hand, SoulProjectileRenderer.ORB * power * (1.0F + 0.08F * Mth.sin(moment.time * 2.0F)), moment.age);
		SoulFlames.flame(light, halo, new Vector3f(hand).add(0.0F, 0.1F, 0.0F), 0.75F * power, moment.age, seed);
		float coming = smooth(moment.time, LIGHT_UP - 3.0F, LIGHT_UP + 1.0F) * (1.0F - smooth(moment.time, shot - 3.0F, shot));
		for (int i = 0; i < MOTES; i++) {
			float way = Mth.frac(moment.time * 0.095F + SoulFlames.random(i + seed));
			float angle = Mth.TWO_PI * SoulFlames.random(i + seed + 30);
			float away = MOTE_DISTANCE * (1.0F - way);
			Vector3f at = new Vector3f(Mth.cos(angle) * away, (2.0F * SoulFlames.random(i + seed + 60) - 1.0F) * away, Mth.sin(angle) * away).add(hand);
			light.cube(false, at, 0.13F * way * coming, angle, MOTE_COLORS[i % MOTE_COLORS.length], 1.0F);
		}
	}

	private static void stars(LightShapes light, Matrix4f bone, float age) {
		Vector3f crown = bone.transformPosition(0.0F, 11.5F * PIXEL, 0.0F, new Vector3f());
		for (int i = 0; i < 4; i++) {
			float angle = age * 0.31F + i * Mth.HALF_PI;
			Vector3f at = new Vector3f(Mth.cos(angle) * 0.81F, 0.09F * Mth.sin(2.0F * angle), Mth.sin(angle) * 0.81F).add(crown);
			light.cube(false, at, 0.15F, Mth.HALF_PI / 2.0F, i % 2 == 0 ? ScavengerColors.MINT : ScavengerColors.GOLD, 1.0F);
		}
	}

	private static float smooth(float value, float from, float to) {
		return (float) Mth.smoothstep(Mth.clamp((value - from) / (to - from), 0.0F, 1.0F));
	}
}
