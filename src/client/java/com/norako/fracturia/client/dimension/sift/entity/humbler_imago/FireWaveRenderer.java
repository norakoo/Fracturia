package com.norako.fracturia.client.dimension.sift.entity.humbler_imago;

import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.client.dimension.sift.entity.harmonizer.LightShapes;
import com.norako.fracturia.dimension.sift.entity.humbler_imago.FireWave;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3f;

/** Dessine une onde de feu : une couronne de flammes au ras du sol, chacune faite de blocs empilés du plus clair au plus sombre. */
public final class FireWaveRenderer extends EntityRenderer<FireWave, FireWaveRenderer.State> {
	private static final int MIN_FLAMES = 14;
	private static final int MAX_FLAMES = 170;
	private static final float FLAMES_PER_BLOCK = 7.0F;
	/** Où s'arrête chaque couleur de la flamme en partant du sol, puis sa largeur : elle s'affine vers le haut. */
	private static final float[] LAYER_TOPS = {0.24F, 0.5F, 0.78F, 1.0F};
	private static final float[] LAYER_WIDTHS = {1.0F, 0.94F, 0.74F, 0.42F};
	/** Les flammes baissent à partir de cette part du chemin. */
	private static final float FADE = 0.62F;

	public FireWaveRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	protected AABB getBoundingBoxForCulling(FireWave wave, float partialTick) {
		return super.getBoundingBoxForCulling(wave, partialTick).inflate(wave.radius(partialTick) + 1.0F);
	}

	@Override
	public void extractRenderState(FireWave wave, State state, float partialTick) {
		super.extractRenderState(wave, state, partialTick);
		state.radius = wave.radius(partialTick);
		state.strength = 1.0F - Mth.smoothstep(Mth.clamp((wave.progress(partialTick) - FADE) / (1.0F - FADE), 0.0F, 1.0F));
		state.height = wave.height();
		state.flicker = wave.tickCount;
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		if (state.strength > 0.03F) {
			LightShapes shapes = new LightShapes();
			int flames = Mth.clamp(Math.round(state.radius * FLAMES_PER_BLOCK), MIN_FLAMES, MAX_FLAMES);
			float width = Math.max(0.3F, Mth.TWO_PI * state.radius / flames * 0.62F);
			for (int i = 0; i < flames; i++) {
				flame(shapes, state, i, Mth.TWO_PI * i / flames, width);
			}
			shapes.submit(poseStack, collector);
		}
		super.submit(state, poseStack, collector, camera);
	}

	private static void flame(LightShapes shapes, State state, int index, float angle, float width) {
		float tall = state.height * state.strength * (0.55F + 0.7F * random(index + state.flicker / 2 * 31));
		float away = state.radius + 0.25F * (random(index + 500) - 0.5F);
		float turn = random(index + 900) * 0.6F - angle;
		float bottom = 0.0F;
		for (int layer = 0; layer < LAYER_TOPS.length; layer++) {
			float top = tall * LAYER_TOPS[layer];
			float side = width * LAYER_WIDTHS[layer] / 2.0F;
			Vector3f center = new Vector3f(Mth.cos(angle) * away, (bottom + top) / 2.0F, Mth.sin(angle) * away);
			shapes.box(false, center, new Vector3f(Mth.cos(turn), 0.0F, -Mth.sin(turn)).mul(side), new Vector3f(0.0F, (top - bottom) / 2.0F, 0.0F), new Vector3f(Mth.sin(turn), 0.0F, Mth.cos(turn)).mul(side),
				ImagoColors.FIRE[layer], 0.95F);
			bottom = top;
		}
		if (index % 2 == 0) {
			// Une braise laissée derrière
			float behind = Math.max(0.0F, state.radius - 0.5F - 0.6F * random(index + 77));
			shapes.cube(false, new Vector3f(Mth.cos(angle) * behind, 0.06F, Mth.sin(angle) * behind), 0.3F * state.strength, index, ImagoColors.FIRE[2 + index / 2 % 2], 0.6F * state.strength);
		}
	}

	/** Un nombre entre 0 et 1, toujours le même pour le même indice. */
	private static float random(int index) {
		return Mth.frac(Mth.abs(Mth.sin(index * 12.9898F) * 437.585F));
	}

	/** Ce qu'il faut savoir d'une onde pour la dessiner. */
	public static final class State extends EntityRenderState {
		private float radius;
		private float strength;
		private float height;
		private int flicker;
	}
}
