package com.norako.fracturia.client.dimension.sift.entity.hunter;

import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.client.dimension.sift.entity.harmonizer.LightShapes;
import com.norako.fracturia.dimension.sift.entity.hunter.SoulWave;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3f;

/** Dessine une onde d'âmes : un croissant de flammes, sombres au pied et pâles au sommet, et les traces qu'il laisse au sol. */
public final class SoulWaveRenderer extends EntityRenderer<SoulWave, SoulWaveRenderer.State> {
	private static final int MIN_FLAMES = 9;
	private static final int MAX_FLAMES = 60;
	private static final float FLAMES_PER_BLOCK = 6.0F;
	/** Où s'arrête chaque étage de la flamme en partant du sol, sa largeur, puis son épaisseur en blocs. */
	private static final float[] TOPS = {0.42F, 0.78F, 1.05F};
	private static final float[] WIDTHS = {0.95F, 0.72F, 0.42F};
	private static final float[] DEPTHS = {0.17F, 0.12F, 0.08F};
	/** Le haut des flammes est rejeté vers l'avant, comme une vague. */
	private static final float[] LEANS = {0.0F, 0.05F, 0.12F};
	private static final float[] TRACKS = {0.4F, 0.8F, 1.25F};
	private static final int[] SPARKS = {HunterColors.ORANGE, HunterColors.CREAM, HunterColors.MINT};
	/** Elle s'éteint à partir de cette part du chemin. */
	private static final float FADE = 0.78F;

	public SoulWaveRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	protected AABB getBoundingBoxForCulling(SoulWave wave, float partialTick) {
		return super.getBoundingBoxForCulling(wave, partialTick).inflate(wave.radius(partialTick) + 1.0F);
	}

	@Override
	public void extractRenderState(SoulWave wave, State state, float partialTick) {
		super.extractRenderState(wave, state, partialTick);
		float progress = wave.progress(partialTick);
		state.radius = wave.radius(partialTick);
		state.height = wave.height(partialTick);
		state.strength = 1.0F - Mth.smoothstep(Mth.clamp((progress - FADE) / (1.0F - FADE), 0.0F, 1.0F));
		state.yaw = wave.getYRot() * Mth.DEG_TO_RAD;
		state.age = wave.tickCount + partialTick;
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		if (state.strength > 0.03F) {
			LightShapes shapes = new LightShapes();
			LightShapes halo = new LightShapes();
			float width = 2.0F * SoulWave.ARC * state.radius;
			int flames = Mth.clamp(Math.round(width * FLAMES_PER_BLOCK), MIN_FLAMES, MAX_FLAMES);
			for (int i = 0; i < flames; i++) {
				flame(shapes, halo, state, i, flames, width / flames);
			}
			for (float behind : TRACKS) {
				track(halo, state, behind, flames);
			}
			shapes.submit(poseStack, collector);
			halo.submit(poseStack, collector.order(1));
		}
		super.submit(state, poseStack, collector, camera);
	}

	/** La direction d'un point du croissant, de -1, un bout, à 1, l'autre. */
	private static Vector3f direction(State state, float place) {
		float angle = state.yaw + place * SoulWave.ARC;
		return new Vector3f(-Mth.sin(angle), 0.0F, Mth.cos(angle));
	}

	private static void flame(LightShapes shapes, LightShapes halo, State state, int index, int flames, float width) {
		float place = 2.0F * (index + 0.5F) / flames - 1.0F;
		float middle = 1.0F - (float) Math.pow(Math.abs(place), 2.6);
		float flicker = 0.7F + 0.3F * Mth.sin(state.age * 1.2F + index * 2.3F + random(index) * 6.0F);
		float tall = state.height * state.strength * (0.35F + 0.65F * middle) * flicker * (index % 2 == 0 ? 0.76F : 1.0F);
		Vector3f ahead = direction(state, place);
		Vector3f aside = new Vector3f(ahead.z, 0.0F, -ahead.x);
		int[] colors = {
			mix(HunterColors.DEEP, HunterColors.CYAN, 0.2F + 0.3F * random(index + 40)),
			mix(HunterColors.TEAL, HunterColors.CYAN, random(index + 80)),
			mix(HunterColors.WATER, HunterColors.MINT, random(index + 120))
		};
		float bottom = 0.0F;
		for (int stage = 0; stage < TOPS.length; stage++) {
			float top = tall * TOPS[stage];
			Vector3f center = new Vector3f(ahead).mul(state.radius + LEANS[stage]).add(0.0F, (bottom + top) / 2.0F, 0.0F);
			shapes.box(false, center, new Vector3f(aside).mul(width * WIDTHS[stage] / 2.0F), new Vector3f(0.0F, (top - bottom) / 2.0F, 0.0F), new Vector3f(ahead).mul(DEPTHS[stage] / 2.0F), colors[stage], 0.96F);
			bottom = top;
		}
		halo.box(true, new Vector3f(ahead).mul(state.radius - 0.12F).add(0.0F, tall * 0.6F, 0.0F), new Vector3f(aside).mul(width / 2.0F), new Vector3f(0.0F, tall * 0.62F, 0.0F), new Vector3f(ahead).mul(0.2F),
			HunterColors.CYAN, 0.12F * middle * state.strength);
		if (index % 3 == 0) {
			// Une étincelle qui monte derrière elle
			float rise = Mth.frac(state.age * 0.11F + random(index + 160));
			float behind = 0.25F + 0.5F * random(index + 200);
			Vector3f at = new Vector3f(ahead).mul(Math.max(0.0F, state.radius - behind)).add(0.0F, 0.06F + tall * 1.1F * rise, 0.0F);
			shapes.cube(false, at, 0.11F * (1.0F - rise) * state.strength, state.age * 0.2F + index, SPARKS[index / 3 % SPARKS.length], 1.0F);
		}
	}

	private static void track(LightShapes shapes, State state, float behind, int flames) {
		float radius = state.radius - behind;
		if (radius < 0.3F) {
			return;
		}
		int parts = Math.max(6, flames / 2);
		float half = SoulWave.ARC * radius / parts;
		for (int i = 0; i < parts; i++) {
			Vector3f ahead = direction(state, 0.96F * (2.0F * (i + 0.5F) / parts - 1.0F));
			Vector3f aside = new Vector3f(ahead.z, 0.0F, -ahead.x);
			shapes.box(true, new Vector3f(ahead).mul(radius).add(0.0F, 0.03F, 0.0F), aside.mul(half), new Vector3f(0.0F, 0.015F, 0.0F), new Vector3f(ahead).mul(0.1F),
				HunterColors.WATER, 0.45F * state.strength * (1.0F - behind / 1.6F));
		}
	}

	private static int mix(int from, int to, float share) {
		return ARGB.srgbLerp(share, ARGB.opaque(from), ARGB.opaque(to));
	}

	/** Un nombre entre 0 et 1, toujours le même pour le même indice. */
	private static float random(int index) {
		return Mth.frac(Mth.abs(Mth.sin(index * 12.9898F) * 437.585F));
	}

	/** Ce qu'il faut savoir d'une onde pour la dessiner. */
	public static final class State extends EntityRenderState {
		private float radius;
		private float height;
		private float strength;
		private float yaw;
		private float age;
	}
}
