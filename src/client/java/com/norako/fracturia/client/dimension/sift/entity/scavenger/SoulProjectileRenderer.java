package com.norako.fracturia.client.dimension.sift.entity.scavenger;

import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.client.dimension.sift.entity.harmonizer.LightShapes;
import com.norako.fracturia.dimension.sift.entity.scavenger.SoulProjectile;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** Dessine un projectile d'âme et sa traînée de cubes, puis son explosion. */
public final class SoulProjectileRenderer extends EntityRenderer<SoulProjectile, SoulProjectileRenderer.State> {
	static final float ORB = 0.25F;
	/** Cubes de traînée entre deux de ses positions. */
	private static final int CUBES = 3;
	private static final int DEBRIS = 26;
	private static final int[] SPARKS = {ScavengerColors.GOLD, ScavengerColors.EMBER, ScavengerColors.MINT};
	private static final int[] SPLINTERS = {ScavengerColors.CYAN, ScavengerColors.MINT, ScavengerColors.GOLD, ScavengerColors.EMBER, ScavengerColors.FLAME};
	private static final Vector3f EAST = new Vector3f(1.0F, 0.0F, 0.0F);
	private static final Vector3f NORTH = new Vector3f(0.0F, 0.0F, -1.0F);

	public SoulProjectileRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	/** Sa traînée et son explosion dépassent largement sa boîte. */
	@Override
	protected AABB getBoundingBoxForCulling(SoulProjectile projectile, float partialTick) {
		return super.getBoundingBoxForCulling(projectile, partialTick).inflate(4.0);
	}

	@Override
	public void extractRenderState(SoulProjectile projectile, State state, float partialTick) {
		super.extractRenderState(projectile, state, partialTick);
		state.age = projectile.tickCount + partialTick;
		state.burst = projectile.hasBurst() ? projectile.burstTime(partialTick) : -1.0F;
		state.trail.clear();
		Vec3 now = projectile.getPosition(partialTick);
		for (Vec3 past : projectile.trail()) {
			state.trail.add(now.vectorTo(past).toVector3f());
		}
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		LightShapes shapes = new LightShapes();
		LightShapes halo = new LightShapes();
		if (state.burst < 0.0F) {
			Vector3f center = new Vector3f(0.0F, state.boundingBoxHeight / 2.0F, 0.0F);
			trail(shapes, halo, state, center);
			SoulFlames.orb(shapes, halo, center, ORB, state.age);
		} else {
			explosion(shapes, halo, state.burst / 20.0F);
		}
		shapes.submit(poseStack, collector);
		halo.submit(poseStack, collector.order(1));
		super.submit(state, poseStack, collector, camera);
	}

	private static void trail(LightShapes shapes, LightShapes halo, State state, Vector3f center) {
		// La position la plus récente est devant lui, à une fraction de tick près : on commence à la suivante
		int count = (state.trail.size() - 2) * CUBES;
		for (int i = 0; i < count; i++) {
			float along = (float) i / CUBES + 1.0F;
			int from = (int) along;
			float left = 1.0F - (float) i / count;
			Vector3f at = new Vector3f(state.trail.get(from)).lerp(state.trail.get(from + 1), along - from).add(center);
			Vector3f drift = new Vector3f(SoulFlames.random(i) - 0.5F, SoulFlames.random(i + 40) - 0.5F, SoulFlames.random(i + 80) - 0.5F);
			halo.cube(true, new Vector3f(drift).mul(0.4F * (1.0F - left)).add(at), 1.3F * ORB * left, i * 0.9F, SoulFlames.mix(left, ScavengerColors.NIGHT, ScavengerColors.CYAN), 0.55F * left);
			if (i % 4 == 0) {
				shapes.cube(false, drift.mul(2.2F * ORB).add(at), 0.5F * ORB * left, i * 1.3F, SPARKS[i / 4 % SPARKS.length], 1.0F);
			}
		}
	}

	/** @param time temps écoulé depuis l'explosion, en secondes */
	private static void explosion(LightShapes shapes, LightShapes halo, float time) {
		Vector3f heart = new Vector3f(0.0F, 0.1F, 0.0F);
		halo.ball(heart, 0.35F + 5.6F * time, ScavengerColors.WHITE, 0.95F * Math.max(0.0F, 1.0F - time / 0.13F));
		halo.ball(heart, 0.3F + 1.6F * (1.0F - (float) Math.exp(-time / 0.07F)), ScavengerColors.CYAN, 0.7F * Math.max(0.0F, 1.0F - time / 0.34F));
		float ring = 1.0F - time / 0.36F;
		if (ring > 0.0F) {
			halo.ring(heart, EAST, NORTH, 2.1F * (1.0F - (float) Math.exp(-time / 0.09F)), 0.15F * ring, 0.16F, 34, 0.0F, ScavengerColors.MINT, 0.9F * ring);
		}
		for (int i = 0; i < DEBRIS; i++) {
			float age = time / 0.65F / (0.6F + 0.4F * SoulFlames.random(i));
			if (age < 1.0F) {
				float angle = Mth.TWO_PI * SoulFlames.random(i + 30);
				float away = 3.75F * (0.35F + 0.65F * SoulFlames.random(i + 60)) * time;
				float rise = 3.75F * (0.3F + 0.9F * SoulFlames.random(i + 90)) * time - 6.25F * time * time;
				shapes.cube(false, new Vector3f(Mth.cos(angle) * away, rise, Mth.sin(angle) * away).add(heart), 0.2F * (1.0F - age) * (0.6F + 0.8F * SoulFlames.random(i + 120)), time * 6.0F + i, SPLINTERS[i % SPLINTERS.length], 1.0F);
			}
		}
	}

	/** Ce qu'il faut savoir d'un projectile pour le dessiner. */
	public static final class State extends EntityRenderState {
		private final List<Vector3f> trail = new ArrayList<>();
		private float age;
		/** Temps écoulé depuis son explosion, en ticks, ou un nombre négatif s'il vole encore. */
		private float burst;
	}
}
