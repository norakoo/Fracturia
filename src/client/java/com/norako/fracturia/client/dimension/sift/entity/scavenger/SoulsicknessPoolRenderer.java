package com.norako.fracturia.client.dimension.sift.entity.scavenger;

import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.client.dimension.sift.entity.harmonizer.LightShapes;
import com.norako.fracturia.dimension.sift.entity.scavenger.SoulsicknessPool;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3f;

/** Dessine une piscine de Soulsickness : des carreaux de lumière qui ondulent, un bord clair, et des flammes d'âme. */
public final class SoulsicknessPoolRenderer extends EntityRenderer<SoulsicknessPool, SoulsicknessPoolRenderer.State> {
	private static final float TILE = 0.25F;
	private static final int TILES = Mth.ceil(SoulsicknessPool.RADIUS / TILE) + 1;
	private static final float SPREAD_TICKS = 7.0F;
	private static final int FLAMES = 10;
	private static final float FLAME_HEIGHT = 0.5F;
	private static final int EMBERS = 9;
	private static final int[] EMBER_COLORS = {ScavengerColors.MINT, ScavengerColors.CYAN, ScavengerColors.GOLD};

	public SoulsicknessPoolRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	/** Ses flammes montent plus haut que sa boîte. */
	@Override
	protected AABB getBoundingBoxForCulling(SoulsicknessPool pool, float partialTick) {
		return super.getBoundingBoxForCulling(pool, partialTick).inflate(0.5, 1.5, 0.5);
	}

	@Override
	public void extractRenderState(SoulsicknessPool pool, State state, float partialTick) {
		super.extractRenderState(pool, state, partialTick);
		state.age = pool.age() + partialTick;
		state.seed = pool.getId() % 1000;
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		float born = 1.0F - Mth.clamp(state.age / SPREAD_TICKS, 0.0F, 1.0F);
		float left = Mth.clamp((SoulsicknessPool.LIFE - state.age) / SoulsicknessPool.FADE, 0.0F, 1.0F);
		float spread = (1.0F - born * born * born) * left;
		if (spread > 0.02F) {
			LightShapes shapes = new LightShapes();
			LightShapes halo = new LightShapes();
			tiles(shapes, state, SoulsicknessPool.RADIUS * spread);
			flames(shapes, halo, state, SoulsicknessPool.RADIUS * spread, spread);
			embers(shapes, state, SoulsicknessPool.RADIUS * spread, spread);
			shapes.submit(poseStack, collector);
			halo.submit(poseStack, collector.order(1));
		}
		super.submit(state, poseStack, collector, camera);
	}

	private static void tiles(LightShapes shapes, State state, float radius) {
		// Deux piscines qui se chevauchent ne sont jamais tout à fait à la même hauteur
		float ground = 0.004F + 0.005F * (state.seed % 4);
		for (int column = -TILES; column <= TILES; column++) {
			for (int row = -TILES; row <= TILES; row++) {
				float x = column * TILE;
				float z = row * TILE;
				float away = Mth.sqrt(x * x + z * z);
				float angle = (float) Mth.atan2(z, x);
				float shore = radius * (0.9F + 0.1F * Mth.sin(3.0F * angle + state.seed) + 0.05F * Mth.sin(7.0F * angle));
				if (away > shore) {
					continue;
				}
				int index = column * 31 + row * 17 + state.seed;
				float wave = 0.5F + 0.5F * Mth.sin(away * 5.4F - state.age * 0.21F + SoulFlames.random(index) * 1.6F);
				boolean edge = away > shore - TILE * 1.05F;
				int color = edge ? SoulFlames.mix(0.5F + 0.5F * Mth.sin(state.age * 0.3F + SoulFlames.random(index + 7) * 6.0F), ScavengerColors.WATER, ScavengerColors.MINT)
					: SoulFlames.random(index + 13) > 0.965F ? SoulFlames.mix(wave, ScavengerColors.EMBER, ScavengerColors.GOLD)
					: SoulFlames.mix(0.12F + 0.55F * wave * wave, ScavengerColors.DEEP, ScavengerColors.FLAME);
				float half = 0.022F + 0.016F * wave;
				shapes.box(false, new Vector3f(x, ground + half, z), new Vector3f(TILE / 2.0F, 0.0F, 0.0F), new Vector3f(0.0F, half, 0.0F), new Vector3f(0.0F, 0.0F, TILE / 2.0F), color, 1.0F);
			}
		}
	}

	private static void flames(LightShapes shapes, LightShapes halo, State state, float radius, float strength) {
		for (int i = 0; i < FLAMES; i++) {
			float away = 0.9F * radius * Mth.sqrt((i + 0.6F) / FLAMES);
			float angle = i * 2.4F + state.seed;
			float height = FLAME_HEIGHT * (0.7F + 0.6F * SoulFlames.random(i + state.seed)) * (1.2F - 0.5F * away / SoulsicknessPool.RADIUS) * strength;
			SoulFlames.flame(shapes, halo, new Vector3f(Mth.cos(angle) * away, 0.03F, Mth.sin(angle) * away), height, state.age, i + state.seed);
		}
	}

	private static void embers(LightShapes shapes, State state, float radius, float strength) {
		for (int i = 0; i < EMBERS; i++) {
			float rise = Mth.frac(state.age * 0.045F + SoulFlames.random(i + state.seed + 40));
			float angle = Mth.TWO_PI * SoulFlames.random(i + state.seed + 60);
			float away = 0.8F * radius * SoulFlames.random(i + state.seed + 80);
			shapes.cube(false, new Vector3f(Mth.cos(angle) * away, 0.05F + 1.5F * rise, Mth.sin(angle) * away), 0.1F * (1.0F - rise) * strength, rise * 5.0F, EMBER_COLORS[i % EMBER_COLORS.length], 1.0F);
		}
	}

	/** Ce qu'il faut savoir d'une piscine pour la dessiner. */
	public static final class State extends EntityRenderState {
		private float age;
		private int seed;
	}
}
