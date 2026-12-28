package com.norako.fracturia.client.dimension.sift.entity.monarch;

import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.client.dimension.sift.entity.harmonizer.LightShapes;
import com.norako.fracturia.dimension.sift.entity.monarch.MonarchFeather;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3f;

/** Dessine une plume du Monarch : un éclat qui scintille, puis la plume qui se forme, se tourne vers sa cible et file. */
public final class MonarchFeatherRenderer extends EntityRenderer<MonarchFeather, MonarchFeatherRenderer.State> {
	private static final float SIZE = 1.25F;
	/** Elle se tourne vers sa cible entre ces deux instants, puis recule un peu juste avant de partir. */
	private static final float AIM = MonarchFeather.FORMING - 11.0F;
	private static final float AIMED = MonarchFeather.FORMING - 4.0F;
	private static final float RECOIL = 0.3F;
	private static final int TRAIL = 6;

	public MonarchFeatherRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	/** Sa traînée dépasse sa boîte. */
	@Override
	protected AABB getBoundingBoxForCulling(MonarchFeather feather, float partialTick) {
		return super.getBoundingBoxForCulling(feather, partialTick).inflate(3.0);
	}

	@Override
	public void extractRenderState(MonarchFeather feather, State state, float partialTick) {
		super.extractRenderState(feather, state, partialTick);
		state.age = feather.tickCount + partialTick;
		state.forming = feather.formingTime(partialTick);
		state.flying = feather.isFlying();
		state.seed = feather.getId() % 100;
		state.aim.set(0.0F, 1.0F, 0.0F);
		if (state.flying) {
			state.aim.set(feather.getDeltaMovement().toVector3f());
		} else if (state.forming > AIM) {
			Player target = feather.target();
			if (target != null) {
				state.aim.set(MonarchFeather.chest(target, partialTick).subtract(feather.getPosition(partialTick)).toVector3f());
			}
		}
		if (state.aim.lengthSquared() > 1.0E-4F) {
			state.aim.normalize();
		} else {
			state.aim.set(0.0F, 1.0F, 0.0F);
		}
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		FeatherShapes feathers = new FeatherShapes();
		LightShapes light = new LightShapes();
		Vector3f center = new Vector3f(0.0F, 0.2F, 0.0F);
		if (state.flying) {
			feathers.add(center, state.aim, state.age * 0.5F, SIZE);
			light.ball(center, 0.36F, MonarchColors.MINT, 0.35F);
			for (int i = 0; i < TRAIL; i++) {
				Vector3f from = new Vector3f(state.aim).mul(-0.5F - 0.44F * i).add(center);
				Vector3f to = new Vector3f(state.aim).mul(-0.94F - 0.44F * i).add(center);
				float left = 1.0F - (float) i / TRAIL;
				light.rod(true, from, to, 0.13F * left, ARGB.srgbLerp(left, ARGB.opaque(MonarchColors.CYAN), ARGB.opaque(MonarchColors.MINT)), 0.65F * left);
			}
		} else if (state.forming > 0.0F) {
			forming(state, center, feathers, light);
		} else {
			// Elle attend : un éclat discret marque l'endroit
			float shine = 0.6F + 0.4F * Mth.sin(state.age * 0.35F + state.seed);
			light.cube(true, center, 0.13F * shine, state.age * 0.08F, MonarchColors.PALE, 0.9F);
			light.ball(center, 0.24F, MonarchColors.MINT, 0.3F * shine);
		}
		feathers.submit(poseStack, collector);
		light.submit(poseStack, collector.order(1));
		super.submit(state, poseStack, collector, camera);
	}

	private static void forming(State state, Vector3f center, FeatherShapes feathers, LightShapes light) {
		float grown = 1.0F - Mth.square(1.0F - Mth.clamp(state.forming / 6.0F, 0.0F, 1.0F));
		float aimed = MonarchEffects.smooth(state.forming, AIM, AIMED);
		Vector3f tip = new Vector3f(0.25F * Mth.sin(state.seed * 2.1F), 1.0F, 0.25F * Mth.cos(state.seed * 1.7F)).lerp(state.aim, aimed);
		if (tip.lengthSquared() < 1.0E-3F) {
			tip.set(state.aim);
		}
		Vector3f at = new Vector3f(state.aim).mul(-RECOIL * MonarchEffects.smooth(state.forming, AIMED, MonarchFeather.FORMING)).add(center);
		feathers.add(at, tip, state.seed + state.age * 0.08F * (1.0F - aimed), SIZE * grown);
		light.ball(at, 0.36F * grown, MonarchColors.MINT, 0.3F);
		float birth = 1.0F - state.forming / 7.0F;
		if (birth > 0.0F) {
			light.ball(at, 0.56F * birth, MonarchColors.WHITE, 0.7F * birth);
			for (int i = 0; i < 5; i++) {
				float angle = i * 1.257F + state.seed;
				light.cube(false, new Vector3f(Mth.cos(angle), Mth.sin(angle * 1.3F), Mth.sin(angle)).mul(0.95F * birth).add(at), 0.12F * (1.0F - birth), angle, MonarchColors.MINT, 1.0F);
			}
		}
	}

	/** Ce qu'il faut savoir d'une plume pour la dessiner. Les durées sont en ticks. */
	public static final class State extends EntityRenderState {
		private final Vector3f aim = new Vector3f(0.0F, 1.0F, 0.0F);
		private float age;
		/** Temps écoulé depuis qu'elle se forme. Négatif avant. */
		private float forming;
		private boolean flying;
		private int seed;
	}
}
