package com.norako.fracturia.client.dimension.sift.entity.humbler_grub;

import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.client.dimension.sift.entity.harmonizer.LightShapes;
import com.norako.fracturia.dimension.sift.entity.humbler_grub.AcidPuddle;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3f;

import java.util.Random;

/**
 * Dessine la flaque d'un Humbler Grub : elle s'étale, bouillonne, clignote de plus en plus vite, puis explose.
 * Tout se déduit du temps écoulé. Les mesures sont en blocs, depuis le sol au centre ; les durées sont en secondes.
 */
public final class AcidPuddleRenderer extends EntityRenderer<AcidPuddle, AcidPuddleRenderer.State> {
	private static final float RADIUS = AcidPuddle.RADIUS;
	private static final float FUSE = AcidPuddle.FUSE / 20.0F;
	/** Durée du clignotement avant l'explosion. */
	private static final float WARNING = 1.1F;

	/** La flaque est faite de carreaux de cette taille. */
	private static final float TILE = 0.25F;
	private static final int TILES = 6;
	private static final int BUBBLES = 16;
	private static final int RISING_DROPS = 12;
	/** Aplatit les boules de lumière au ras du sol. */
	private static final float HALO_FLATNESS = 0.24F;

	private static final int[] SPLASH = {AcidColors.ACID, AcidColors.GREEN, AcidColors.PALE};
	private static final int[] DEBRIS = {AcidColors.ACID, AcidColors.GREEN, AcidColors.PALE, AcidColors.YELLOW};
	private static final Vector3f EAST = new Vector3f(1.0F, 0.0F, 0.0F);
	private static final Vector3f NORTH = new Vector3f(0.0F, 0.0F, -1.0F);

	/** Des nombres au hasard, toujours les mêmes : chaque bulle garde sa place d'une image à l'autre. */
	private static final float[][] RANDOM = new float[200][6];

	static {
		Random random = new Random(7);
		for (float[] line : RANDOM) {
			for (int i = 0; i < line.length; i++) {
				line[i] = random.nextFloat();
			}
		}
	}

	public AcidPuddleRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	/** Son explosion dépasse largement sa boîte. */
	@Override
	protected AABB getBoundingBoxForCulling(AcidPuddle puddle, float partialTick) {
		return super.getBoundingBoxForCulling(puddle, partialTick).inflate(2.0);
	}

	@Override
	public void extractRenderState(AcidPuddle puddle, State state, float partialTick) {
		super.extractRenderState(puddle, state, partialTick);
		state.seconds = (puddle.age() + partialTick) / 20.0F;
		state.seed = puddle.getId() % RANDOM.length;
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		LightShapes shapes = new LightShapes();
		LightShapes light = new LightShapes();
		burst(shapes, state, state.seconds, 34, 2.6F, 0.6F, 0.18F, SPLASH);
		if (state.seconds < FUSE) {
			float spread = 1.0F - (float) Math.exp(-state.seconds / 0.09F);
			float warning = Mth.clamp((state.seconds - FUSE + WARNING) / WARNING, 0.0F, 1.0F);
			float blink = blink(warning);
			puddle(shapes, state.seconds, spread, warning, blink);
			bubbles(shapes, state, spread, warning);
			halo(light, state.seconds, spread, blink);
		} else {
			float time = state.seconds - FUSE;
			burst(shapes, state, time, 60, 4.4F, 0.95F, 0.23F, DEBRIS);
			explosion(light, time);
		}
		shapes.submit(poseStack, collector);
		// La lumière vient après : dessinée en premier, elle cacherait ce qu'elle entoure.
		poseStack.pushPose();
		if (state.seconds < FUSE) {
			poseStack.scale(1.0F, HALO_FLATNESS, 1.0F);
		}
		light.submit(poseStack, collector.order(1));
		poseStack.popPose();
		super.submit(state, poseStack, collector, camera);
	}

	/** De 0 à 1 : à quel point la flaque blanchit, de plus en plus vite. */
	private static float blink(float warning) {
		float time = warning * WARNING;
		return warning * (0.5F + 0.5F * Mth.sin(Mth.TWO_PI * (1.5F * time + 4.2F * time * time) - 1.6F));
	}

	/** La lueur que la flaque répand autour d'elle. */
	private static void halo(LightShapes light, float time, float spread, float blink) {
		Vector3f center = new Vector3f(0.0F, 0.1F, 0.0F);
		float radius = RADIUS * 1.35F * spread * (1.0F + 0.08F * Mth.sin(4.0F * time) + 0.2F * blink);
		// Deux boules presque pareilles : leurs couches s'intercalent, et la lueur s'éteint en douceur.
		light.ball(center, radius, AcidColors.ACID, 0.18F + 0.2F * blink);
		light.ball(center, radius * 0.88F, AcidColors.ACID, 0.18F + 0.2F * blink);
	}

	/** La flaque elle-même : des carreaux qui montent et descendent, plus clairs au centre, plus verts au bord. */
	private static void puddle(LightShapes shapes, float time, float spread, float warning, float blink) {
		for (int column = -TILES; column <= TILES; column++) {
			for (int row = -TILES; row <= TILES; row++) {
				float x = column * TILE;
				float z = row * TILE;
				float away = Mth.sqrt(x * x + z * z) / RADIUS;
				float edge = 1.0F + 0.15F * Mth.sin(9.2F * column + 6.8F * row);
				if (away >= edge || away > spread * 1.15F) {
					continue;
				}
				float swell = 0.14F * warning * Math.max(0.0F, 1.0F - away) * (0.6F + 0.4F * Mth.sin(26.0F * time));
				float height = 0.03F + 0.044F * (1.0F - away * 0.7F) + 0.022F * Mth.sin(5.0F * time + 1.6F * column + 1.2F * row) + swell;
				int color = mix(Mth.clamp(1.6F * away - 0.75F, 0.0F, 1.0F), AcidColors.ACID, AcidColors.GREEN);
				color = mix(Math.max(0.0F, 0.55F - away), color, AcidColors.PALE);
				slab(shapes, x, z, height, mix(0.8F * blink, color, AcidColors.WHITE));
			}
		}
	}

	private static void slab(LightShapes shapes, float x, float z, float height, int color) {
		float half = height / 2.0F;
		shapes.box(false, new Vector3f(x, half + 0.005F, z), new Vector3f(TILE / 2.0F, 0.0F, 0.0F), new Vector3f(0.0F, half, 0.0F), new Vector3f(0.0F, 0.0F, TILE / 2.0F), color, 1.0F);
	}

	/** Des bulles qui enflent et crèvent, et des gouttes qui s'élèvent. */
	private static void bubbles(LightShapes shapes, State state, float spread, float warning) {
		float time = state.seconds;
		for (int i = 0; i < BUBBLES; i++) {
			float[] random = random(state, i + 20);
			float life = Mth.frac(time * (0.7F + 0.6F * random[3] + 1.2F * warning) + random[4]);
			boolean popping = life > 0.88F;
			float size = (0.125F + 0.175F * random[2]) * Math.min(1.0F, life / 0.6F) * (popping ? 1.25F : 1.0F);
			float radius = RADIUS * 0.85F * Mth.sqrt(random[0]);
			if (radius < RADIUS * spread) {
				shapes.cube(false, around(random[1], radius, 0.06F + size * 0.35F + (popping ? 0.09F : 0.0F)), size, 0.0F, i % 2 == 0 ? AcidColors.ACID : AcidColors.PALE, 0.9F);
			}
		}
		for (int i = 0; i < RISING_DROPS; i++) {
			float[] random = random(state, i + 50);
			float way = Mth.frac(time * 0.55F * (0.6F + random[3]) + random[4]);
			shapes.cube(false, around(random[1], RADIUS * 0.9F * Mth.sqrt(random[0]) * spread, 0.12F + 1.06F * way), 0.094F * (1.0F - way), 0.0F, AcidColors.ACID, 1.0F);
		}
	}

	private static void explosion(LightShapes light, float time) {
		Vector3f heart = new Vector3f(0.0F, 0.5F, 0.0F);
		float flash = 1.0F - time / 0.26F;
		if (flash > 0.0F) {
			light.ball(heart, 0.5F + 2.1F * (float) Math.pow(1.0F - flash, 0.6), AcidColors.WHITE, flash);
		}
		float glow = 1.0F - time / 0.5F;
		if (glow > 0.0F) {
			light.ball(heart, 0.5F + 2.0F * (float) Math.pow(1.0F - glow, 0.6), AcidColors.ACID, 0.85F * glow);
			float radius = 0.4F + 4.0F * (float) Math.pow(time, 0.8);
			light.ring(new Vector3f(0.0F, 0.02F, 0.0F), EAST, NORTH, radius, 0.28F * glow, 0.19F * glow + 0.03F, 44, 0.0F, mix(1.0F - glow, AcidColors.PALE, AcidColors.ACID), 0.75F * glow);
		}
	}

	/** Une gerbe de gouttes, qui retombent et disparaissent. */
	private static void burst(LightShapes shapes, State state, float time, int count, float speed, float life, float size, int[] colors) {
		if (time >= life) {
			return;
		}
		for (int i = 0; i < count; i++) {
			float[] random = random(state, i * 3 + count);
			float age = time / life / (0.6F + 0.4F * random[4]);
			if (age < 1.0F) {
				float height = 0.2F + speed * (0.3F + 0.9F * random[2]) * time - 4.5F * time * time;
				Vector3f at = around(random[0], speed * (0.35F + 0.65F * random[1]) * time, Math.max(0.05F, height));
				shapes.cube(false, at, size * (1.0F - age) * (0.6F + 0.8F * random[3]), time * 6.0F * random[1], colors[i % colors.length], 1.0F);
			}
		}
	}

	/** @param turn de 0 à 1, la place autour du centre */
	private static Vector3f around(float turn, float radius, float height) {
		return new Vector3f(Mth.cos(Mth.TWO_PI * turn) * radius, height, Mth.sin(Mth.TWO_PI * turn) * radius);
	}

	private static int mix(float part, int from, int to) {
		return ARGB.srgbLerp(part, ARGB.opaque(from), ARGB.opaque(to));
	}

	private static float[] random(State state, int index) {
		return RANDOM[(index + state.seed) % RANDOM.length];
	}

	/** Ce qu'il faut savoir d'une flaque pour la dessiner. */
	public static final class State extends EntityRenderState {
		private float seconds;
		private int seed;
	}
}
