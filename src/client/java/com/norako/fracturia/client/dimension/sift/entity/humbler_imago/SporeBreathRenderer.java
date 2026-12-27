package com.norako.fracturia.client.dimension.sift.entity.humbler_imago;

import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.client.dimension.sift.entity.harmonizer.LightShapes;
import com.norako.fracturia.dimension.sift.entity.humbler_imago.SporeBreath;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/** Dessine le grand nuage de spores : des bouffées qui sortent du dos de l'Imago, volent par-dessus lui et s'étalent à l'arrivée. */
public final class SporeBreathRenderer extends EntityRenderer<SporeBreath, SporeBreathRenderer.State> {
	private static final int PUFFS = 130;
	private static final float[][] RANDOM = new float[PUFFS][6];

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

	public SporeBreathRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	/** Il va du dos de l'Imago jusqu'au joueur : on le dessine toujours. */
	@Override
	protected AABB getBoundingBoxForCulling(SporeBreath breath, float partialTick) {
		Vector3f origin = breath.origin();
		return super.getBoundingBoxForCulling(breath, partialTick).inflate(SporeBreath.RADIUS, SporeBreath.HEIGHT, SporeBreath.RADIUS)
			.expandTowards(origin.x, origin.y + SporeBreath.ARCH, origin.z);
	}

	@Override
	public void extractRenderState(SporeBreath breath, State state, float partialTick) {
		super.extractRenderState(breath, state, partialTick);
		state.age = breath.tickCount + partialTick;
		state.origin = breath.origin();
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		List<Puff> puffs = new ArrayList<>();
		LightShapes shapes = new LightShapes();
		float shown = Mth.smoothstep(Mth.clamp((SporeBreath.LIFE - state.age) / SporeBreath.FADE, 0.0F, 1.0F));
		for (int i = 0; i < PUFFS; i++) {
			puff(puffs, shapes, state, i, shown);
		}
		// Les plus lointaines d'abord : on voit ainsi au travers de celles de devant
		Vector3f eye = camera.pos.subtract(state.x, state.y, state.z).toVector3f();
		puffs.sort(Comparator.comparing((Puff puff) -> -puff.center.distanceSquared(eye)));
		for (Puff puff : puffs) {
			float half = puff.size / 2.0F;
			float cos = Mth.cos(puff.turn) * half;
			float sin = Mth.sin(puff.turn) * half;
			shapes.box(false, puff.center, new Vector3f(cos, 0.0F, -sin), new Vector3f(0.0F, half * 0.8F, 0.0F), new Vector3f(sin, 0.0F, cos), puff.color, puff.alpha);
		}
		shapes.submit(poseStack, collector);
		super.submit(state, poseStack, collector, camera);
	}

	private static void puff(List<Puff> puffs, LightShapes shapes, State state, int index, float shown) {
		float[] random = RANDOM[index];
		float time = (state.age - SporeBreath.RELEASE * index / (float) PUFFS) / SporeBreath.FLIGHT;
		if (time <= 0.0F || shown <= 0.0F) {
			return;
		}
		float way = Math.min(1.0F, time);
		float eased = way * way * (3.0F - 2.0F * way);
		float angle = Mth.TWO_PI * random[0] + 0.012F * state.age * (random[3] > 0.5F ? 1.0F : -1.0F);
		float away = SporeBreath.RADIUS * 0.9F * Mth.sqrt(random[1]);
		Vector3f rest = new Vector3f(Mth.cos(angle) * away, 0.5F + 1.7F * random[2] * (1.0F - 0.5F * random[1]), Mth.sin(angle) * away);
		Vector3f at = new Vector3f(state.origin).lerp(rest, eased);
		float spread = Mth.sin(Mth.PI * way);
		at.add(2.4F * (random[4] - 0.5F) * spread, SporeBreath.ARCH * 4.0F * way * (1.0F - way) * (0.75F + 0.4F * random[5]) + 0.08F * Mth.sin(state.age * 0.1F + index), 2.4F * (random[2] - 0.5F) * spread);
		float size = (0.9F + 1.5F * random[5]) * Math.min(1.0F, 0.35F + time * 1.6F) * (0.4F + 0.6F * shown);
		puffs.add(new Puff(at, size, Mth.HALF_PI * random[3] + 0.03F * state.age, ImagoColors.SPORES[index % 2], (index % 3 == 0 ? 0.3F : 0.2F) * shown));
		if (index % 2 == 0) {
			Vector3f spore = new Vector3f(at).add(0.8F * (random[1] - 0.5F), 0.8F * (random[2] - 0.5F), 0.8F * (random[3] - 0.5F));
			shapes.cube(false, spore, 0.17F * shown, state.age * 0.15F + index, ImagoColors.SPORES[2], 1.0F);
		}
	}

	/** Ce qu'il faut savoir d'un nuage pour le dessiner. */
	public static final class State extends EntityRenderState {
		private float age;
		private Vector3f origin = new Vector3f();
	}
}
