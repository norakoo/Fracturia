package com.norako.fracturia.client.dimension.sift.entity.trapper;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.client.dimension.sift.entity.harmonizer.LightShapes;
import com.norako.fracturia.dimension.sift.entity.trapper.MagicPillar;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix3f;
import org.joml.Vector3f;

import java.util.Random;

/**
 * Dessine un pilier magique : il jaillit du sol, rosit quand il va exploser, puis explose ou se brise.
 * Tout se déduit du temps écoulé. Les mesures sont en blocs, depuis le sol sous le pilier ; les durées sont en ticks.
 */
public final class MagicPillarRenderer extends EntityRenderer<MagicPillar, MagicPillarRenderer.State> {
	private static final RenderType VEINS = RenderTypes.entityTranslucentCull(Fracturia.id("textures/entity/sift/trapper/magic_pillar.png"));
	private static final float TEXTURE_SIZE = 64.0F;
	private static final float PIXEL = 1.0F / 16.0F;

	/** Taille du pilier, en pixels. */
	private static final float WIDTH = 20.0F;
	private static final float HEIGHT = 32.0F;
	private static final float DEPTH = 6.0F;

	/** Distance au centre du cercle, et part de ce cercle dessinée au pied de chaque pilier. */
	private static final float CIRCLE = 2.5F;
	private static final float ARC = Mth.TWO_PI / 8.0F;
	private static final int ARC_STEPS = 4;
	private static final float ARC_LIFE = 18.0F;

	/** Durée de la montée en couleur avant l'explosion. */
	private static final float WARNING = 24.0F;
	private static final float BLAST_RADIUS = 2.5F;

	private static final int SHARDS = 10;
	private static final int MOTES = 5;
	private static final int[] EARTH = {TrapperColors.ICE, TrapperColors.LILAC, TrapperColors.MINT};
	private static final int[] PIECES = {TrapperColors.MINT, TrapperColors.PINK, TrapperColors.PALE, TrapperColors.ICE};
	private static final int[] SPARKS = {TrapperColors.MINT, TrapperColors.PINK, TrapperColors.PALE, TrapperColors.VIVID};
	private static final Vector3f EAST = new Vector3f(1.0F, 0.0F, 0.0F);
	private static final Vector3f NORTH = new Vector3f(0.0F, 0.0F, -1.0F);

	/** Des nombres au hasard, toujours les mêmes : chaque éclat garde sa place d'une image à l'autre. */
	private static final float[][] RANDOM = new float[200][6];

	static {
		Random random = new Random(7);
		for (float[] line : RANDOM) {
			for (int i = 0; i < line.length; i++) {
				line[i] = random.nextFloat();
			}
		}
	}

	public MagicPillarRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	/** Son explosion dépasse largement sa boîte. */
	@Override
	protected AABB getBoundingBoxForCulling(MagicPillar pillar, float partialTick) {
		return super.getBoundingBoxForCulling(pillar, partialTick).inflate(BLAST_RADIUS);
	}

	@Override
	public void extractRenderState(MagicPillar pillar, State state, float partialTick) {
		super.extractRenderState(pillar, state, partialTick);
		state.stage = pillar.state();
		state.age = pillar.age(partialTick);
		state.sinceEnd = pillar.sinceEnd(partialTick);
		state.struck = Math.max(0.0F, 1.0F - pillar.sinceStruck(partialTick) / 4.0F);
		float warning = Mth.clamp(1.0F - pillar.timeLeft(partialTick) / WARNING, 0.0F, 1.0F);
		state.charge = warning * warning * (3.0F - 2.0F * warning);
		state.angle = pillar.angle();
		state.seed = Math.floorMod(pillar.getId() * 13, RANDOM.length);
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		if (state.age > 0.0F) {
			LightShapes solid = new LightShapes();
			LightShapes glass = new LightShapes();
			LightShapes light = new LightShapes();
			switch (state.stage) {
				case STANDING -> standing(state, solid, glass, light, poseStack, collector);
				case BROKEN -> broken(state, solid, light);
				case EXPLODED -> exploded(state, solid, light);
			}
			solid.submit(poseStack, collector);
			glass.submit(poseStack, collector.order(1));
			light.submit(poseStack, collector.order(2));
		}
		super.submit(state, poseStack, collector, camera);
	}

	// ---- Debout

	private static void standing(State state, LightShapes solid, LightShapes glass, LightShapes light, PoseStack poseStack, SubmitNodeCollector collector) {
		float rise = rise(state.age);
		float shake = 0.05F * (state.charge * Mth.sin(state.age * 3.5F + state.seed) + state.struck * Mth.sin(state.age * 5.0F));
		Matrix3f turn = turn(state);
		Vector3f foot = turn.transform(new Vector3f(shake, 0.0F, 0.0F));
		float height = HEIGHT * PIXEL * rise;

		// La paroi est une lumière à peine plus petite que la boîte de ses veines, pour rester derrière elles
		int wall = mix(0.75F * state.charge, TrapperColors.MINT, TrapperColors.VIVID);
		Vector3f middle = turn.transform(new Vector3f(0.0F, height / 2.0F, 0.0F)).add(foot);
		glass.box(false, middle,
			turn.transform(new Vector3f(WIDTH * PIXEL * 0.485F, 0.0F, 0.0F)),
			turn.transform(new Vector3f(0.0F, height * 0.495F, 0.0F)),
			turn.transform(new Vector3f(0.0F, 0.0F, DEPTH * PIXEL * 0.45F)),
			mix(state.struck, wall, TrapperColors.WHITE), 0.3F + 0.25F * state.charge + 0.3F * state.struck);
		collector.submitCustomGeometry(poseStack, VEINS, (pose, buffer) -> new Box(pose, buffer, turn, foot, height - HEIGHT * PIXEL).draw());

		shards(state, solid, turn, foot);
		motes(state, solid, turn, foot, rise);
		circle(state, light);
		burst(solid, state, state.age, 8, 1.9F, 8.0F, 0.16F, 0.0F, EARTH);
		if (state.struck > 0.0F) {
			light.ball(new Vector3f(0.0F, 1.0F, 0.0F), 0.4F + 0.6F * (1.0F - state.struck), TrapperColors.WHITE, 0.8F * state.struck);
		}
	}

	/** Il dépasse un peu sa taille en sortant, puis se cale. */
	private static float rise(float age) {
		if (age >= 5.0F) {
			return 1.0F;
		}
		return age < 2.0F ? 1.06F * Mth.sin(age / 2.0F * Mth.HALF_PI) : 1.0F + 0.06F * Mth.cos((age - 2.0F) / 3.0F * Mth.PI * 1.5F) * (1.0F - (age - 2.0F) / 3.0F);
	}

	/** Sa largeur suit le cercle ; il penche à peine, chacun à sa façon. */
	private static Matrix3f turn(State state) {
		return new Matrix3f().rotateY(-state.angle - Mth.HALF_PI).rotateX((3.0F * random(state, 20)[0] - 1.5F) * 2.0F * Mth.DEG_TO_RAD);
	}

	/** Des éclats de glace plantés autour de son pied. */
	private static void shards(State state, LightShapes solid, Matrix3f turn, Vector3f foot) {
		for (int i = 0; i < SHARDS; i++) {
			float[] random = random(state, i * 7);
			float around = (i + 0.5F) / SHARDS * Mth.TWO_PI;
			float grown = Mth.clamp((state.age - i * 0.4F) / 5.0F, 0.0F, 1.0F);
			float tall = (5.5F + 6.0F * random[0]) * PIXEL * grown;
			if (tall <= 0.0F) {
				continue;
			}
			Vector3f at = turn.transform(new Vector3f(Mth.cos(around) * (10.5F + random[4]) * PIXEL, tall * 0.36F, Mth.sin(around) * (4.5F + random[5]) * PIXEL)).add(foot);
			Matrix3f lean = new Matrix3f(turn).rotateXYZ(26.0F * Mth.sin(around) * Mth.DEG_TO_RAD, random[1], -26.0F * Mth.cos(around) * Mth.DEG_TO_RAD);
			int color = mix(random[3] * 0.6F, mix(random[1], TrapperColors.ICE, TrapperColors.DEEP_ICE), TrapperColors.LILAC);
			solid.box(false, at,
				lean.transform(new Vector3f((1.2F + 0.8F * random[2]) * PIXEL, 0.0F, 0.0F)),
				lean.transform(new Vector3f(0.0F, tall / 2.0F, 0.0F)),
				lean.transform(new Vector3f(0.0F, 0.0F, (1.2F + 0.7F * random[3]) * PIXEL)), color, 1.0F);
		}
	}

	/** Des cubes de lumière qui montent le long de ses parois. */
	private static void motes(State state, LightShapes solid, Matrix3f turn, Vector3f foot, float rise) {
		int color = mix(state.charge, TrapperColors.MINT, TrapperColors.PALE);
		for (int i = 0; i < MOTES; i++) {
			float[] random = random(state, i * 5 + 90);
			float way = Mth.frac(state.age / 20.0F * (0.35F + 0.4F * random[0]) + random[1]);
			Vector3f at = turn.transform(new Vector3f(22.0F * (random[2] - 0.5F) * PIXEL, 38.0F * way * rise * PIXEL, 14.0F * (random[3] - 0.5F) * PIXEL)).add(foot);
			solid.cube(false, at, (1.1F + 1.5F * random[4]) * Mth.sin(Mth.PI * way) * PIXEL, state.age * 0.1F * random[0], color, 1.0F);
		}
	}

	/** Le cercle au sol qui relie les piliers au moment où ils sortent. Chacun en dessine sa part. */
	private static void circle(State state, LightShapes light) {
		float strength = Math.min(1.0F, state.age / 1.5F) * Mth.clamp((ARC_LIFE - state.age) / 8.0F, 0.0F, 1.0F);
		if (strength <= 0.0F) {
			return;
		}
		for (int i = 0; i < ARC_STEPS; i++) {
			light.rod(true, onCircle(state, (float) i / ARC_STEPS), onCircle(state, (i + 1.0F) / ARC_STEPS), 0.09F, TrapperColors.VIVID, 0.8F * strength);
		}
	}

	private static Vector3f onCircle(State state, float part) {
		float angle = state.angle + ARC * (part - 0.5F);
		return new Vector3f(CIRCLE * (Mth.cos(angle) - Mth.cos(state.angle)), 0.04F, CIRCLE * (Mth.sin(angle) - Mth.sin(state.angle)));
	}

	// ---- Fini

	/** Il tombe en morceaux, sans exploser. */
	private static void broken(State state, LightShapes solid, LightShapes light) {
		Matrix3f turn = turn(state);
		float left = 1.0F - state.sinceEnd / 16.0F;
		if (left <= 0.0F) {
			return;
		}
		float time = state.sinceEnd / 20.0F;
		for (int i = 0; i < 26; i++) {
			float[] random = random(state, i * 7 + 3);
			Vector3f at = turn.transform(new Vector3f(1.25F * (random[0] - 0.5F) + 3.7F * (random[0] - 0.5F) * time, 1.9F * random[1], 0.25F * (random[2] - 0.5F) + 3.1F * (random[3] - 0.5F) * time));
			at.y = Math.max(0.06F, at.y + 2.1F * random[4] * time - 9.4F * time * time);
			solid.cube(false, at, (2.0F + 2.6F * random[5]) * PIXEL * (float) Math.pow(left, 0.6), state.sinceEnd * 0.3F * random[1], PIECES[i % PIECES.length], 1.0F);
		}
		float flash = 1.0F - state.sinceEnd / 3.0F;
		if (flash > 0.0F) {
			light.ball(new Vector3f(0.0F, 1.0F, 0.0F), 0.5F + 0.6F * (1.0F - flash), TrapperColors.WHITE, 0.8F * flash);
		}
	}

	private static void exploded(State state, LightShapes solid, LightShapes light) {
		float time = state.sinceEnd / 20.0F;
		Vector3f heart = new Vector3f(0.0F, 0.95F, 0.0F);
		float radius = 1.5F * (1.0F - (float) Math.exp(-time / 0.07F));
		float glow = Math.max(0.0F, 1.0F - time / 0.34F);
		light.ball(heart, radius * 0.55F, TrapperColors.WHITE, (float) Math.pow(glow, 1.5));
		light.ball(heart, radius, TrapperColors.VIVID, 0.75F * glow);
		float ring = Math.max(0.0F, 1.0F - time / 0.5F);
		light.ring(new Vector3f(0.0F, 0.02F, 0.0F), EAST, NORTH, BLAST_RADIUS * (1.0F - (float) Math.exp(-time / 0.1F)), 0.14F * ring, 0.15F, 26, 0.0F, TrapperColors.PINK, 0.8F * ring);
		burst(solid, state, state.sinceEnd, 13, 4.8F, 14.0F, 0.22F, 0.95F, SPARKS);
	}

	/** Une gerbe d'éclats, qui retombent et disparaissent. */
	private static void burst(LightShapes solid, State state, float ticks, int count, float speed, float life, float size, float from, int[] colors) {
		if (ticks >= life) {
			return;
		}
		float time = ticks / 20.0F;
		for (int i = 0; i < count; i++) {
			float[] random = random(state, i * 3 + count);
			float age = ticks / life / (0.6F + 0.4F * random[4]);
			if (age < 1.0F) {
				float away = speed * (0.35F + 0.65F * random[1]) * time;
				float height = from + speed * (0.3F + 0.9F * random[2]) * time - 5.0F * time * time;
				Vector3f at = new Vector3f(Mth.cos(Mth.TWO_PI * random[0]) * away, Math.max(0.05F, height), Mth.sin(Mth.TWO_PI * random[0]) * away);
				solid.cube(false, at, size * (1.0F - age) * (0.6F + 0.8F * random[3]), time * 6.0F * random[1], colors[i % colors.length], 1.0F);
			}
		}
	}

	private static int mix(float part, int from, int to) {
		return ARGB.srgbLerp(part, ARGB.opaque(from), ARGB.opaque(to));
	}

	private static float[] random(State state, int index) {
		return RANDOM[(index + state.seed) % RANDOM.length];
	}

	/**
	 * La boîte texturée de ses veines. Tant qu'il sort du sol, le bas reste caché dessous.
	 *
	 * @param sunk hauteur de son pied, de moins 2 blocs à 0
	 */
	private record Box(PoseStack.Pose pose, VertexConsumer buffer, Matrix3f turn, Vector3f foot, float sunk) {
		private void draw() {
			float x = WIDTH / 2.0F;
			float z = DEPTH / 2.0F;
			// Les quatre côtés, dans l'ordre du dépliage, puis le dessus
			side(-x, z, -x, -z, 0.0F, DEPTH);
			side(-x, -z, x, -z, DEPTH, WIDTH);
			side(x, -z, x, z, DEPTH + WIDTH, DEPTH);
			side(x, z, -x, z, 2.0F * DEPTH + WIDTH, WIDTH);
			face(new Vector3f(-x, HEIGHT, z), new Vector3f(x, HEIGHT, z), new Vector3f(x, HEIGHT, -z), new Vector3f(-x, HEIGHT, -z), DEPTH, 0.0F, WIDTH, DEPTH);
		}

		private void side(float fromX, float fromZ, float toX, float toZ, float u, float wide) {
			face(new Vector3f(fromX, HEIGHT, fromZ), new Vector3f(toX, HEIGHT, toZ), new Vector3f(toX, 0.0F, toZ), new Vector3f(fromX, 0.0F, fromZ), u, DEPTH, wide, HEIGHT);
		}

		/** On voit chaque face des deux côtés, à travers la paroi. On la dessine donc dans les deux sens, pour qu'elle reste claire. */
		private void face(Vector3f a, Vector3f b, Vector3f c, Vector3f d, float u, float v, float wide, float tall) {
			corner(a, u, v);
			corner(b, u + wide, v);
			corner(c, u + wide, v + tall);
			corner(d, u, v + tall);

			corner(d, u, v + tall);
			corner(c, u + wide, v + tall);
			corner(b, u + wide, v);
			corner(a, u, v);
		}

		private void corner(Vector3f pixel, float u, float v) {
			Vector3f at = turn.transform(new Vector3f(pixel.x * PIXEL, pixel.y * PIXEL + sunk, pixel.z * PIXEL)).add(foot);
			buffer.addVertex(pose, at.x, at.y, at.z)
				.setColor(-1)
				.setUv(u / TEXTURE_SIZE, v / TEXTURE_SIZE)
				.setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT)
				.setNormal(pose, 0.0F, 1.0F, 0.0F);
		}
	}

	/** Ce qu'il faut savoir d'un pilier pour le dessiner. Les durées sont en ticks. */
	public static final class State extends EntityRenderState {
		private MagicPillar.State stage = MagicPillar.State.STANDING;
		private float age;
		private float sinceEnd;
		/** De 0 à 1 : à quel point il vient d'être frappé, et à quel point il est près d'exploser. */
		private float struck;
		private float charge;
		private float angle;
		private int seed;
	}
}
