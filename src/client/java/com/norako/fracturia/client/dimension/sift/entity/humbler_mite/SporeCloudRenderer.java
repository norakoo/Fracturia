package com.norako.fracturia.client.dimension.sift.entity.humbler_mite;

import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.client.dimension.sift.entity.harmonizer.LightShapes;
import com.norako.fracturia.dimension.sift.entity.humbler_mite.SporeCloud;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * Dessine l'explosion d'un Humbler Mite, puis le nuage qu'elle laisse. Tout se déduit du temps écoulé.
 * Les mesures sont en blocs, depuis le sol au centre du nuage ; les durées sont en secondes.
 */
public final class SporeCloudRenderer extends EntityRenderer<SporeCloud, SporeCloudRenderer.State> {
	private static final int PINK = 0xFF69B0;
	private static final int RED = 0xFF5484;
	private static final int MINT = 0xB2F6D0;
	private static final int CREAM = 0xECCEA0;
	private static final int GREEN = 0x5DA266;
	private static final int WHITE = 0xFFFAF5;
	private static final int[] DEBRIS = {PINK, RED, CREAM, MINT, GREEN};
	private static final int PUFF_PINK = 0xFF78B6;
	private static final int PUFF_PURPLE = 0xBE54B0;
	private static final int PUFF_MINT = 0xAAE8C6;

	private static final int PUFFS = 46;
	private static final int SPORES = 34;
	private static final int DEBRIS_COUNT = 46;
	private static final float DEBRIS_LIFE = 0.85F;
	/** Hauteur d'où part l'explosion. */
	private static final float HEART = 0.6F;
	private static final float GROUND = 0.03F;

	private static final Vector3f EAST = new Vector3f(1.0F, 0.0F, 0.0F);
	private static final Vector3f NORTH = new Vector3f(0.0F, 0.0F, -1.0F);

	/** Des nombres au hasard, toujours les mêmes : chaque bouffée garde sa place d'une image à l'autre. */
	private static final float[][] RANDOM = new float[200][6];

	static {
		Random random = new Random(7);
		for (float[] line : RANDOM) {
			for (int i = 0; i < line.length; i++) {
				line[i] = random.nextFloat();
			}
		}
	}

	private record Puff(Vector3f center, float size, float turn, int color, float alpha) {
	}

	public SporeCloudRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(SporeCloud cloud, State state, float partialTick) {
		super.extractRenderState(cloud, state, partialTick);
		state.seconds = (cloud.age() + partialTick) / 20.0F;
		state.seed = cloud.getId() % RANDOM.length;
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		LightShapes shapes = new LightShapes();
		explosion(shapes, state);
		Vector3f eye = camera.pos.subtract(state.x, state.y, state.z).toVector3f();
		cloud(shapes, state, eye);
		shapes.submit(poseStack, collector);
		super.submit(state, poseStack, collector, camera);
	}

	private static void explosion(LightShapes shapes, State state) {
		float time = state.seconds;
		Vector3f heart = new Vector3f(0.0F, HEART, 0.0F);
		float flash = 1.0F - time / 0.28F;
		if (flash > 0.0F) {
			shapes.ball(heart, 0.5F + 2.1F * (float) Math.pow(1.0F - flash, 0.6F), WHITE, flash);
		}
		float glow = 1.0F - time / 0.45F;
		if (glow > 0.0F) {
			shapes.ball(heart, 0.5F + 2.5F * (float) Math.pow(1.0F - glow, 0.6F), PINK, 0.8F * glow);
			float radius = 0.4F + 7.0F * (float) Math.pow(time, 0.8F);
			shapes.ring(new Vector3f(0.0F, GROUND, 0.0F), EAST, NORTH, radius, 0.28F * glow, 0.19F * glow + 0.03F, 44, 0.0F, ARGB.srgbLerp(1.0F - glow, ARGB.opaque(WHITE), ARGB.opaque(PINK)), 0.7F * glow);
		}
		for (int i = 0; i < DEBRIS_COUNT && time < DEBRIS_LIFE; i++) {
			debris(shapes, time, i, random(state, i * 3));
		}
	}

	/** Un morceau projeté, qui retombe et disparaît. */
	private static void debris(LightShapes shapes, float time, int index, float[] random) {
		float age = time / DEBRIS_LIFE / (0.6F + 0.4F * random[4]);
		if (age >= 1.0F) {
			return;
		}
		float angle = Mth.TWO_PI * random[0];
		float out = 3.9F * (0.35F + 0.65F * random[1]) * time;
		float height = HEART + 3.9F * (0.3F + 0.9F * random[2]) * time - 4.4F * time * time;
		Vector3f at = new Vector3f(Mth.cos(angle) * out, Math.max(GROUND, height), Mth.sin(angle) * out);
		shapes.cube(false, at, 0.21F * (1.0F - age) * (0.6F + 0.8F * random[3]), time * 6.0F * random[1], DEBRIS[index % DEBRIS.length], 1.0F);
	}

	private static void cloud(LightShapes shapes, State state, Vector3f eye) {
		float time = state.seconds - 0.05F;
		float life = SporeCloud.LIFE / 20.0F;
		if (time <= 0.0F || time >= life) {
			return;
		}
		float grown = 1.0F - (float) Math.exp(-time / 0.16F);
		float left = Mth.clamp((life - time) * 20.0F / SporeCloud.FADE, 0.0F, 1.0F);
		float shown = Mth.smoothstep(left);

		List<Puff> puffs = new ArrayList<>();
		for (int i = 0; i < PUFFS; i++) {
			puffs.add(puff(time, grown, shown, i, random(state, i + 60)));
		}
		// Les plus lointaines d'abord : on voit ainsi au travers de celles de devant.
		puffs.sort(Comparator.comparing((Puff puff) -> -puff.center.distanceSquared(eye)));
		for (Puff puff : puffs) {
			float half = puff.size / 2.0F;
			float cos = Mth.cos(puff.turn) * half;
			float sin = Mth.sin(puff.turn) * half;
			shapes.box(false, puff.center, new Vector3f(cos, 0.0F, -sin), new Vector3f(0.0F, half, 0.0F), new Vector3f(sin, 0.0F, cos), puff.color, puff.alpha);
		}
		for (int i = 0; i < SPORES; i++) {
			spore(shapes, time, grown * shown, i, random(state, i + 130));
		}
	}

	/** Une bouffée du nuage, qui tourne lentement autour du centre. Les bouffées sont plus basses au bord. */
	private static Puff puff(float time, float grown, float shown, int index, float[] random) {
		float away = 0.92F * (float) Math.pow(random[0], 0.55);
		float radius = SporeCloud.RADIUS * away * grown;
		float angle = Mth.TWO_PI * random[1] + 0.35F * time * (random[2] > 0.5F ? 1.0F : -1.0F);
		float size = (0.44F + 0.5F * random[4]) * grown * (0.55F + 0.45F * shown);
		float height = 0.06F + (0.12F + 0.94F * random[2] * (1.0F - 0.55F * away * away)) * grown + 0.08F * Mth.sin(1.7F * time + 7.0F * random[3]);
		int color = index % 5 == 0 ? PUFF_MINT : ARGB.srgbLerp(random[5], ARGB.opaque(PUFF_PINK), ARGB.opaque(PUFF_PURPLE));
		Vector3f center = new Vector3f(Mth.cos(angle) * radius, Math.max(size / 2.0F + GROUND, height), Mth.sin(angle) * radius);
		return new Puff(center, size, 0.7F * time * (random[5] - 0.5F) + Mth.HALF_PI * random[0], color, (0.26F + 0.14F * random[3]) * shown);
	}

	/** Une petite spore brillante qui monte, encore et encore. */
	private static void spore(LightShapes shapes, float time, float strength, int index, float[] random) {
		float way = Mth.frac(time * 0.35F * (0.6F + random[3]) + random[4]);
		float radius = SporeCloud.RADIUS * 0.92F * Mth.sqrt(random[0]) * strength;
		float angle = Mth.TWO_PI * random[1] + 0.5F * time;
		Vector3f at = new Vector3f(Mth.cos(angle) * radius, 0.06F + 1.5F * way, Mth.sin(angle) * radius);
		shapes.cube(false, at, 0.095F * Mth.sin(Mth.PI * way) * strength, 0.0F, index % 2 == 0 ? WHITE : MINT, 0.95F);
	}

	private static float[] random(State state, int index) {
		return RANDOM[(index + state.seed) % RANDOM.length];
	}

	/** Ce qu'il faut savoir d'un nuage pour le dessiner. */
	public static final class State extends EntityRenderState {
		private float seconds;
		private int seed;
	}
}
