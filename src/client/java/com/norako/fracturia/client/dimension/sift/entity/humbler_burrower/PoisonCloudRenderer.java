package com.norako.fracturia.client.dimension.sift.entity.humbler_burrower;

import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.client.dimension.sift.entity.harmonizer.LightShapes;
import com.norako.fracturia.dimension.sift.entity.humbler_burrower.PoisonCloud;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/** Dessine une motte de poison qui éclate, puis son petit nuage. Mesures en blocs depuis le sol, durées en secondes. */
public final class PoisonCloudRenderer extends EntityRenderer<PoisonCloud, PoisonCloudRenderer.State> {
	private static final int[] DEBRIS = {PoisonColors.PALE, PoisonColors.GREEN, PoisonColors.SOIL, PoisonColors.BRIGHT};
	private static final int DEBRIS_COUNT = 22;
	private static final float DEBRIS_LIFE = 0.5F;
	private static final int PUFFS = 20;
	private static final int BUBBLES = 12;

	/** Des nombres au hasard, toujours les mêmes : chaque bouffée garde sa place d'une image à l'autre. */
	private static final float[][] RANDOM = new float[64][5];

	static {
		Random random = new Random(11);
		for (float[] line : RANDOM) {
			for (int i = 0; i < line.length; i++) {
				line[i] = random.nextFloat();
			}
		}
	}

	private record Puff(Vector3f center, float size, float turn, int color, float alpha) {
	}

	public PoisonCloudRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(PoisonCloud cloud, State state, float partialTick) {
		super.extractRenderState(cloud, state, partialTick);
		state.seconds = (cloud.age() + partialTick) / 20.0F;
		state.seed = cloud.getId() * 7 % RANDOM.length;
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		LightShapes shapes = new LightShapes();
		float time = state.seconds;
		for (int i = 0; i < DEBRIS_COUNT && time < DEBRIS_LIFE; i++) {
			debris(shapes, time, i, random(state, i));
		}
		cloud(shapes, state, camera.pos.subtract(state.x, state.y, state.z).toVector3f());
		shapes.submit(poseStack, collector);
		super.submit(state, poseStack, collector, camera);
	}

	/** Un morceau projeté, qui retombe et disparaît. */
	private static void debris(LightShapes shapes, float time, int index, float[] random) {
		float age = time / DEBRIS_LIFE;
		float angle = Mth.TWO_PI * random[0];
		float out = 3.4F * (0.3F + 0.7F * random[1]) * time;
		float height = 0.15F + 4.2F * (0.3F + 0.8F * random[2]) * time - 9.0F * time * time;
		Vector3f at = new Vector3f(Mth.cos(angle) * out, Math.max(0.05F, height), Mth.sin(angle) * out);
		shapes.cube(false, at, 0.24F * (1.0F - age * age) * (0.5F + 0.8F * random[3]), time * 9.0F * random[1], DEBRIS[index % DEBRIS.length], 1.0F);
	}

	private static void cloud(LightShapes shapes, State state, Vector3f eye) {
		float time = state.seconds;
		float left = Mth.clamp((PoisonCloud.LIFE / 20.0F - time) * 20.0F / PoisonCloud.FADE, 0.0F, 1.0F);
		float grown = 1.0F - (float) Math.exp(-time / 0.14F);
		float shown = Mth.smoothstep(left);
		if (shown <= 0.0F) {
			return;
		}
		List<Puff> puffs = new ArrayList<>();
		for (int i = 0; i < PUFFS; i++) {
			puffs.add(puff(time, grown, shown, i, random(state, i + 23)));
		}
		// Les plus lointaines d'abord : on voit ainsi au travers de celles de devant
		puffs.sort(Comparator.comparing((Puff puff) -> -puff.center.distanceSquared(eye)));
		for (Puff puff : puffs) {
			float half = puff.size / 2.0F;
			float cos = Mth.cos(puff.turn) * half;
			float sin = Mth.sin(puff.turn) * half;
			shapes.box(false, puff.center, new Vector3f(cos, 0.0F, -sin), new Vector3f(0.0F, half, 0.0F), new Vector3f(sin, 0.0F, cos), puff.color, puff.alpha);
		}
		for (int i = 0; i < BUBBLES; i++) {
			float[] random = random(state, i + 45);
			float way = Mth.frac(time * (0.5F + 0.5F * random[3]) + random[4]);
			float radius = PoisonCloud.RADIUS * 0.85F * Mth.sqrt(random[0]) * grown;
			Vector3f at = new Vector3f(Mth.cos(Mth.TWO_PI * random[1]) * radius, 0.05F + 1.1F * way, Mth.sin(Mth.TWO_PI * random[1]) * radius);
			shapes.cube(false, at, 0.1F * Mth.sin(Mth.PI * way) * shown, 0.0F, PoisonColors.PALE, 0.95F);
		}
	}

	private static Puff puff(float time, float grown, float shown, int index, float[] random) {
		float away = 0.88F * Mth.sqrt(random[0]);
		float angle = Mth.TWO_PI * random[1] + 0.5F * time * (random[2] > 0.5F ? 1.0F : -1.0F);
		float size = (0.36F + 0.4F * random[4]) * grown * (0.5F + 0.5F * shown);
		float height = size / 2.0F + 0.04F + 0.6F * random[2] * (1.0F - 0.6F * away) * grown + 0.05F * Mth.sin(2.0F * time + 7.0F * random[3]);
		float radius = PoisonCloud.RADIUS * away * grown;
		Vector3f center = new Vector3f(Mth.cos(angle) * radius, height, Mth.sin(angle) * radius);
		return new Puff(center, size, Mth.HALF_PI * random[3] + 0.4F * time, index % 3 == 0 ? PoisonColors.BRIGHT : PoisonColors.GREEN, (0.3F + 0.14F * random[3]) * shown);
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
