package com.norako.fracturia.client.dimension.sift.entity.harmonizer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.norako.fracturia.client.dimension.sift.entity.sprout.IchorColors;
import com.norako.fracturia.dimension.sift.entity.harmonizer.Harmonizer;
import com.norako.fracturia.dimension.sift.entity.harmonizer.HarmonizerAction;
import com.norako.fracturia.dimension.sift.entity.harmonizer.HarmonizerSummons;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.List;
import java.util.Random;

/**
 * Les effets visuels de l'Harmonizer. Tout se déduit du temps écoulé depuis le début de son action : le serveur n'envoie rien de plus.
 * Les mesures sont en pixels, dans le repère de son modèle : y vers le bas, le sol à 24, l'avant vers -z. Les instants sont en secondes.
 */
final class HarmonizerEffects {
	private static final float SCALE = Harmonizer.SCALE / 16.0F;
	private static final float FEET = 24.0F;
	/** Retard de l'animation sur l'action, en ticks : c'est la durée du fondu. */
	private static final float DELAY = 2.0F;

	private static final int MAUVE = 0x9646FF;
	private static final int PINK = 0xE678FF;
	private static final int VIOLET = 0xB040FF;
	private static final int PALE = 0xFFEBFF;
	private static final int YELLOW = 0xFFD640;
	private static final int STONE = 0x787382;
	private static final int DARK = 0x1A1028;

	private static final Vector3f EAST = new Vector3f(1.0F, 0.0F, 0.0F);
	private static final Vector3f NORTH = new Vector3f(0.0F, 0.0F, -1.0F);

	/** Où passe la feuille de sa tentacule entre 0,9 et 1,225 seconde : son milieu, puis la moitié de sa largeur. */
	private static final float LEAF_START = 0.9F;
	private static final float LEAF_STEP = 0.025F;
	private static final float[][] LEAF = {
		{-20.1F, -67.9F, 21.9F, 4.2F, 0.0F, 2.6F},
		{-20.0F, -68.4F, 19.9F, 4.0F, 0.1F, 3.0F},
		{-19.7F, -71.0F, 14.3F, 3.9F, -0.3F, 3.1F},
		{-14.7F, -74.4F, 7.8F, 4.1F, -0.2F, 2.8F},
		{-8.0F, -76.5F, -1.5F, 4.3F, -0.1F, 2.5F},
		{-2.0F, -75.6F, -13.9F, 4.5F, 0.0F, 2.1F},
		{1.8F, -70.8F, -27.4F, 4.7F, 0.0F, 1.6F},
		{2.4F, -62.1F, -40.2F, 4.9F, 0.0F, 1.1F},
		{0.8F, -48.7F, -51.2F, 5.0F, 0.0F, 0.7F},
		{-1.6F, -34.8F, -56.9F, 5.0F, 0.0F, 0.4F},
		{-2.7F, -15.9F, -57.2F, 5.0F, -0.1F, 0.2F},
		{-2.7F, 1.5F, -51.7F, 5.0F, -0.1F, 0.2F},
		{-2.6F, 9.8F, -44.8F, 5.0F, -0.1F, 0.2F},
		{-2.4F, 12.9F, -39.8F, 5.0F, -0.2F, 0.2F},
	};
	private static final float TENTACLE_HIT = 1.2F;
	private static final Vector3f TENTACLE_IMPACT = new Vector3f(-6.0F, 0.0F, -50.0F);

	private static final float BEAMS_LEAVE = 1.3F;
	private static final float CRY_START = 1.1F;
	private static final float CRY_END = 2.6F;
	private static final float ORB = 1.0F;
	private static final float SLAM = 4.3F;
	private static final float FALL = 3.05F;
	private static final float BURST = 4.7F;

	/** Des nombres au hasard, toujours les mêmes : chaque éclat garde sa trajectoire d'une image à l'autre. */
	private static final float[][] RANDOM = new float[400][6];

	static {
		Random random = new Random(7);
		for (float[] line : RANDOM) {
			for (int i = 0; i < line.length; i++) {
				line[i] = random.nextFloat();
			}
		}
	}

	/**
	 * Ce qu'il faut savoir de lui pour une image.
	 *
	 * @param ticks  temps écoulé depuis le début de l'action
	 * @param age    temps écoulé depuis qu'il existe, en ticks
	 * @param ground hauteur du sol par rapport à ses pieds, en blocs
	 * @param rifts  les failles, par rapport à ses pieds, en blocs
	 * @param linked vrai s'il a au moins un faisceau
	 */
	record State(HarmonizerAction action, float ticks, float age, float yaw, float ground, List<Vec3> rifts, boolean linked, float beamHeight) {
	}

	private final State state;
	private final LightShapes shapes = new LightShapes();
	/** Instant de l'animation. */
	private final float t;
	private final float ground;

	private HarmonizerEffects(State state) {
		this.state = state;
		t = (state.ticks - DELAY) / 20.0F;
		ground = FEET - state.ground / SCALE - 0.3F;
	}

	static void submit(State state, PoseStack poseStack, SubmitNodeCollector collector) {
		HarmonizerEffects effects = new HarmonizerEffects(state);
		effects.draw();
		poseStack.pushPose();
		poseStack.rotateDegrees(Axis.YP, 180.0F - state.yaw);
		poseStack.scale(-SCALE, -SCALE, SCALE);
		poseStack.translate(0.0F, -FEET, 0.0F);
		effects.shapes.submit(poseStack, collector);
		poseStack.popPose();
	}

	private void draw() {
		switch (state.action) {
			case TENTACLE -> tentacle();
			case LINK_START -> linkStart();
			case SUMMON -> summon();
			case VORTEX -> vortex();
			case STUN -> stun();
			case DEATH -> death();
			default -> {
			}
		}
		if (state.linked) {
			Vector3f heart = heart();
			shapes.ball(heart, 9.0F + wave(0.2F), MAUVE, 0.55F);
			shapes.ball(heart, 5.0F, PALE, 0.9F);
		}
	}

	/** D'où partent ses faisceaux. */
	private Vector3f heart() {
		return new Vector3f(0.0F, FEET - state.beamHeight / SCALE, 0.0F);
	}

	// ---- Tentacule

	private void tentacle() {
		for (int i = 0; i < LEAF.length - 1; i++) {
			float passed = t - LEAF_START - (i + 1) * LEAF_STEP;
			float fade = passed < 0.0F ? 0.0F : 1.0F - passed / 0.14F;
			if (fade > 0.0F) {
				Vector3f from = new Vector3f(LEAF[i][0], LEAF[i][1], LEAF[i][2]);
				Vector3f to = new Vector3f(LEAF[i + 1][0], LEAF[i + 1][1], LEAF[i + 1][2]);
				Vector3f along = new Vector3f(to).sub(from).mul(0.51F);
				Vector3f side = new Vector3f(LEAF[i][3], LEAF[i][4], LEAF[i][5]);
				Vector3f up = new Vector3f(along).cross(side).normalize().mul(0.6F);
				shapes.box(true, new Vector3f(from).add(to).mul(0.5F), side, up, along, mix(MAUVE, PINK, fade), 0.6F * fade * Math.min(1.0F, i / 4.0F));
			}
		}
		float since = t - TENTACLE_HIT;
		if (since >= 0.0F) {
			Vector3f impact = onGround(TENTACLE_IMPACT.x, TENTACLE_IMPACT.z);
			float fade = 1.0F - since / 0.45F;
			flatRing(impact, 8.0F + 75.0F * since, 4.0F * fade, 2.5F, 36, 0.0F, MAUVE, fade);
			burst(impact, since, 26, 70.0F, 0.7F, PINK, 2.6F, 0, true);
			cracks(impact, 5.0F, 11.0F, since, 0.9F);
		}
	}

	// ---- Liens de vie

	private void linkStart() {
		Vector3f heart = heart();
		if (t < BEAMS_LEAVE) {
			float charge = step(t, 0.35F, BEAMS_LEAVE);
			shapes.ball(heart, 3.0F + 11.0F * charge + wave(0.12F), MAUVE, 0.9F * charge);
			shapes.ball(heart, 2.0F + 6.0F * charge, PALE, charge);
			// La vie est aspirée vers lui.
			for (int i = 0; i < 34; i++) {
				float[] random = RANDOM[i];
				float way = Mth.frac(t * 1.1F + random[3]);
				float radius = 60.0F * (float) Math.pow(1.0F - way, 1.5) + 4.0F;
				float angle = Mth.TWO_PI * (random[0] + 0.6F * way);
				shapes.cube(false, new Vector3f(heart).add(Mth.cos(angle) * radius, (random[1] - 0.35F) * 50.0F * (1.0F - way), Mth.sin(angle) * radius),
					(1.0F + 2.2F * way) * step(t, 0.2F, 0.6F), way * 4.0F, IchorColors.at(random[2] + t / 2.0F), 1.0F);
			}
			return;
		}
		float fade = 1.0F - (t - BEAMS_LEAVE) / 0.5F;
		if (fade > 0.0F) {
			shapes.ball(heart, 9.0F + 16.0F * (1.0F - fade), MAUVE, 0.9F * fade);
			flatRing(heart, 10.0F + 90.0F * (1.0F - fade), 3.0F * fade, 3.0F * fade, 40, 0.0F, PINK, fade);
		}
	}

	// ---- Cri et invocation

	private void summon() {
		float shake = Mth.sin(t * 13.0F);
		Vector3f mouth = t < CRY_START ? new Vector3f(0.0F, -44.0F, -6.0F) : new Vector3f(2.0F * shake, -32.5F, -17.0F);
		float charge = step(t, 0.2F, 0.9F) * (1.0F - step(t, CRY_START - 0.05F, CRY_START + 0.05F));
		if (charge > 0.0F) {
			for (int i = 0; i < 30; i++) {
				float[] random = RANDOM[i + 40];
				float way = Mth.frac(t * 1.3F + random[3]);
				float radius = 62.0F * (float) Math.pow(1.0F - way, 1.4);
				float angle = Mth.TWO_PI * random[0];
				shapes.cube(true, new Vector3f(mouth).add(Mth.cos(angle) * radius, (random[1] - 0.4F) * 50.0F * (1.0F - way), Mth.sin(angle) * radius * 0.7F),
					(1.0F + 1.6F * way) * charge, 0.0F, mix(MAUVE, PINK, random[2]), 0.9F);
			}
			shapes.ball(mouth, 1.0F + 5.0F * charge, PINK, 0.8F * charge);
		}
		if (t > CRY_START && t < CRY_END + 0.5F) {
			shapes.ball(mouth, 6.0F + wave(0.07F), PINK, 0.6F * (1.0F - step(t, CRY_END - 0.1F, CRY_END + 0.2F)));
			Vector3f front = new Vector3f(0.18F * shake, 0.17F, -1.0F).normalize();
			Vector3f across = new Vector3f(front).cross(0.0F, 1.0F, 0.0F).normalize();
			Vector3f over = new Vector3f(front).cross(across);
			for (int i = 0; i < 6; i++) {
				float way = (t - CRY_START - 0.02F - i * 0.26F) / 0.6F;
				if (way > 0.0F && way < 1.0F) {
					shapes.ring(new Vector3f(front).mul(4.0F + 58.0F * way).add(mouth), across, over, 5.0F + 27.0F * way, 1.6F, 1.6F, 30, 0.0F, mix(PINK, MAUVE, way), 0.8F * (1.0F - way));
				}
			}
		}
		for (int i = 0; i < 3; i++) {
			float way = (t - CRY_START - 0.03F - i * 0.42F) / 0.75F;
			if (way > 0.0F && way < 1.0F) {
				groundWave(onGround(0.0F, 0.0F), 14.0F + 100.0F * way, 1.0F - way, i == 0 ? 9.0F : 6.0F, MAUVE);
			}
		}
		for (int i = 0; i < state.rifts.size(); i++) {
			rift(inModel(state.rifts.get(i)), (state.ticks - HarmonizerSummons.opening(i)) / 20.0F, i);
		}
	}

	/** Une faille s'ouvre dans le sol, laisse passer un Sifter, puis se referme. */
	private void rift(Vector3f place, float since, int seed) {
		float radius = 9.0F * step(since, 0.0F, 0.2F) * (1.0F - step(since, 1.1F, 1.6F));
		if (since < 0.0F || radius < 0.5F) {
			return;
		}
		shapes.hole(place, radius, DARK, 0.95F);
		flatRing(place, radius + 1.0F, 1.1F, 1.4F, 24, 0.0F, MAUVE, 1.0F);
		for (int i = 0; i < 4; i++) {
			float way = Mth.frac(since * 2.2F + i / 4.0F);
			flatRing(new Vector3f(place).sub(0.0F, 34.0F * way, 0.0F), radius * (1.0F - 0.35F * way) + 0.5F, 3.4F, 1.2F, 18, 0.0F, mix(MAUVE, PINK, way),
				0.45F * (1.0F - way) * (1.0F - step(since, 0.7F, 1.2F)));
		}
		burst(place, since - 0.25F, 16, 62.0F, 0.7F, MAUVE, 2.4F, seed + 2, true);
	}

	// ---- Vortex

	private void vortex() {
		Vector3f center = onGround(0.0F, 0.0F);
		float since = t - SLAM;
		if (since >= 0.0F) {
			slam(center, since);
			return;
		}
		float grown = step(t, ORB - 0.3F, ORB + 0.7F);
		float pull = step(t, ORB, ORB + 0.8F) * (1.0F - step(t, 4.1F, SLAM));
		shapes.hole(center, 13.0F * grown, DARK, 0.9F);
		orb(new Vector3f(center).sub(0.0F, 8.0F, 0.0F), 11.0F * grown * (1.0F + 0.18F * step(t, 3.5F, 4.1F)));
		if (pull <= 0.0F) {
			return;
		}
		// Tout tourne et tombe vers l'orbe.
		for (int i = 0; i < 90; i++) {
			float[] random = RANDOM[i + 100];
			float way = Mth.frac(t * (0.55F + 0.35F * step(t, 1.5F, 3.0F)) + random[3]);
			float radius = 9.0F + 112.0F * (float) Math.pow(1.0F - way, 1.1);
			float angle = Mth.TWO_PI * random[0] + 7.0F * way + t * 1.2F;
			float before = angle - 0.16F * (1.0F + way);
			float height = -2.0F - 52.0F * random[1] * way * (1.0F - way) - 4.0F * random[2];
			shapes.rod(true, new Vector3f(Mth.cos(before) * (radius + 3.0F), height, Mth.sin(before) * (radius + 3.0F)).add(center),
				new Vector3f(Mth.cos(angle) * radius, height, Mth.sin(angle) * radius).add(center),
				0.7F + random[2], mix(MAUVE, PINK, random[4]), 0.8F * pull * Math.min(1.0F, 5.0F * way));
		}
		for (int i = 0; i < 3; i++) {
			float way = Mth.frac(t * 0.9F + i / 3.0F);
			flatRing(center, 16.0F + 106.0F * (1.0F - way), 0.7F, 1.8F, 48, 0.0F, MAUVE, 0.6F * pull * way);
		}
	}

	private void orb(Vector3f center, float radius) {
		if (radius < 0.3F) {
			return;
		}
		float beat = 1.0F + 0.05F * wave(0.23F);
		shapes.ball(center, radius * 1.9F * beat, MAUVE, 0.4F);
		shapes.shell(center, radius * 1.15F * beat, VIOLET, 0.5F);
		shapes.ball(center, radius * 0.95F, 0x7828E6, 0.9F);
		shapes.ball(center, radius * 0.5F * (1.0F + 0.12F * wave(0.17F)), PALE, 1.0F);
		// Trois traits de lumière tournent autour.
		for (int i = 0; i < 3; i++) {
			float speed = i == 0 ? 2.1F : i == 1 ? -1.7F : 1.4F;
			float tilt = (i == 0 ? 20.0F : i == 1 ? -24.0F : 62.0F) * Mth.DEG_TO_RAD;
			float size = radius * (1.45F + 0.15F * i);
			Vector3f last = null;
			for (int step = 0; step <= 26; step++) {
				float angle = Mth.TWO_PI * (step / 40.0F + t * speed * 0.55F + i / 3.0F);
				Vector3f next = new Vector3f(Mth.cos(angle), 0.0F, Mth.sin(angle)).rotateX(tilt).rotateZ(tilt * 0.7F).mul(size).add(center);
				float bright = step / 26.0F;
				if (last != null) {
					shapes.rod(true, last, next, 1.5F * bright, mix(MAUVE, 0xFFC8FF, bright), 0.9F * bright);
				}
				last = next;
			}
		}
	}

	private void slam(Vector3f center, float since) {
		cracks(center, 11.0F, 24.0F, since, 1.4F);
		for (int i = 0; i < 3; i++) {
			float way = (since - i * 0.09F) / 0.6F;
			if (way > 0.0F && way < 1.0F) {
				groundWave(center, 12.0F + (66.0F - 13.0F * i) * easeOut(way), 1.0F - way, 16.0F - 5.0F * i, MAUVE);
			}
		}
		float flash = 1.0F - since / 0.3F;
		Vector3f heart = new Vector3f(center).sub(0.0F, 6.0F, 0.0F);
		if (flash > 0.0F) {
			shapes.ball(heart, 16.0F + 46.0F * (1.0F - flash), MAUVE, 0.9F * flash);
			shapes.ball(heart, 9.0F + 16.0F * (1.0F - flash), PALE, flash);
		}
		burst(heart, since, 60, 120.0F, 0.95F, MAUVE, 4.0F, 5, true);
		burst(heart, since, 30, 90.0F, 1.1F, STONE, 4.0F, 3, false);
	}

	// ---- Étourdi

	private void stun() {
		float lap = Mth.TWO_PI * t / 2.8F;
		Vector3f above = new Vector3f(-10.0F * Mth.cos(lap + 0.6F), -49.0F, 5.0F * Mth.sin(lap));
		for (int i = 0; i < 6; i++) {
			int color = i % 2 == 0 ? PINK : YELLOW;
			for (int tail = 0; tail < 6; tail++) {
				float angle = Mth.TWO_PI * i / 6.0F + lap - 0.09F * tail;
				Vector3f at = new Vector3f(Mth.cos(angle) * 15.0F, 2.0F * Mth.sin(2.0F * angle), Mth.sin(angle) * 15.0F).add(above);
				if (tail == 0) {
					shapes.cube(false, at, 2.6F, angle, color, 1.0F);
				} else {
					shapes.cube(true, at, 2.0F - 0.25F * tail, 0.0F, color, 0.5F - 0.08F * tail);
				}
			}
		}
	}

	// ---- Mort

	private void death() {
		Vector3f heart = new Vector3f(0.0F, t < 1.7F ? -40.0F : -50.0F, 3.0F);
		float[] spasms = {0.12F, 0.75F, 1.3F};
		for (int i = 0; i < spasms.length; i++) {
			burst(heart, t - spasms[i], 16, 70.0F, 0.6F, PINK, 2.6F, i + 1, true);
		}
		// Des rais de lumière percent sa peau, de plus en plus nombreux.
		int rays = (int) (11.0F * step(t, 0.7F, 2.4F));
		float fade = 1.0F - step(t, 2.5F, 2.8F);
		for (int i = 0; i < rays && fade > 0.0F; i++) {
			float[] random = RANDOM[i + 200];
			float angle = Mth.TWO_PI * i * 0.382F + t * 0.5F;
			float tilt = -0.5F + 1.2F * random[1];
			Vector3f way = new Vector3f(Mth.cos(angle) * Mth.cos(tilt), -Mth.sin(tilt), Mth.sin(angle) * Mth.cos(tilt));
			float length = (26.0F + 30.0F * random[2]) * step(t, 0.7F + i * 0.14F, 1.0F + i * 0.14F);
			Vector3f from = new Vector3f(way).mul(7.0F).add(heart);
			shapes.rod(true, from, new Vector3f(way).mul(9.0F + length * 0.5F).add(heart), 3.2F, PINK, 0.5F * fade);
			shapes.rod(true, from, new Vector3f(way).mul(9.0F + length).add(heart), 1.5F, PALE, 0.55F * fade);
		}
		Vector3f center = onGround(0.0F, 0.0F);
		float fallen = t - FALL;
		if (fallen >= 0.0F) {
			burst(center, fallen, 30, 60.0F, 0.8F, STONE, 3.4F, 6, false);
			if (fallen < 0.5F) {
				groundWave(center, 14.0F + 80.0F * fallen, 1.0F - fallen / 0.5F, 4.0F, MAUVE);
			}
		}
		float since = t - BURST;
		if (fallen > 0.5F) {
			soul(center, fallen, 1.0F - step(since, 0.3F, 1.2F));
		}
		Vector3f body = new Vector3f(center).sub(0.0F, 10.0F, 0.0F);
		if (since < 0.0F) {
			float charge = step(since, -0.5F, 0.0F);
			shapes.ball(body, 8.0F + 16.0F * charge, MAUVE, 0.8F * charge);
			shapes.ball(body, 3.0F + 7.0F * charge, PALE, charge);
			return;
		}
		float flash = Math.max(0.0F, 1.0F - since / 0.55F);
		shapes.ball(body, 20.0F + 60.0F * (1.0F - flash), VIOLET, flash);
		shapes.ball(body, 12.0F + 18.0F * (1.0F - flash), PALE, flash * flash);
		for (int i = 0; i < 3; i++) {
			float way = (since - 0.08F * i) / 0.9F;
			if (way > 0.0F && way < 1.0F) {
				groundWave(center, 10.0F + 180.0F * easeOut(way), 1.0F - way, 14.0F - 4.0F * i, VIOLET);
			}
		}
		burst(body, since, 70, 95.0F, 1.2F, VIOLET, 3.4F, 7, true);
	}

	/** Son âme s'en va, par petits morceaux. */
	private void soul(Vector3f center, float since, float strength) {
		for (int i = 0; i < 40; i++) {
			float[] random = RANDOM[i + 240];
			float way = Mth.frac(since * 0.55F + random[3]);
			float spread = 44.0F * (1.0F + 0.3F * way);
			shapes.cube(true, new Vector3f((random[0] - 0.5F) * spread + 3.0F * Mth.sin(6.0F * way + 9.0F * random[4]), -4.0F - 62.0F * way, (random[1] - 0.5F) * spread).add(center),
				2.0F * (1.0F - way) * step(since, 0.5F, 1.3F) * strength, 0.0F, mix(MAUVE, 0x78DCFF, random[2]), 0.9F);
		}
	}

	// ---- Formes communes

	private Vector3f onGround(float x, float z) {
		return new Vector3f(x, ground, z);
	}

	/** Un point du monde, donné par rapport à ses pieds, dans le repère du modèle. */
	private Vector3f inModel(Vec3 offset) {
		Vector3f point = offset.toVector3f().rotateY(-(180.0F - state.yaw) * Mth.DEG_TO_RAD);
		return new Vector3f(-point.x / SCALE, FEET - point.y / SCALE - 0.3F, point.z / SCALE);
	}

	/** Un anneau à plat, dont les blocs montent. */
	private void flatRing(Vector3f center, float radius, float height, float thickness, int count, float jagged, int color, float alpha) {
		if (alpha > 0.0F && height > 0.0F) {
			shapes.ring(center, EAST, NORTH, radius, -height, thickness, count, jagged, color, alpha);
		}
	}

	private void groundWave(Vector3f center, float radius, float strength, float height, int color) {
		flatRing(center, radius, height * strength, 2.2F, 56, 0.5F, color, 0.75F * strength);
		flatRing(center, radius * 0.93F, height * 0.5F * strength, 2.0F, 56, 0.0F, PINK, 0.6F * strength);
		flatRing(center, radius * 0.8F, 0.8F, 3.0F, 56, 0.0F, MAUVE, 0.35F * strength);
	}

	/** Un trou et huit fissures, qui s'effacent. */
	private void cracks(Vector3f center, float hole, float length, float since, float life) {
		float alpha = 0.85F * (1.0F - step(since, life * 0.6F, life));
		shapes.hole(center, hole * step(since, -0.05F, 0.1F), DARK, alpha);
		for (int i = 0; i < 8; i++) {
			float angle = i * Mth.TWO_PI / 8.0F + 0.35F * RANDOM[i][0];
			float reach = length * (0.7F + 0.6F * RANDOM[i][1]) * step(since, -0.05F, 0.12F);
			Vector3f way = new Vector3f(Mth.cos(angle), 0.0F, Mth.sin(angle));
			Vector3f side = new Vector3f(-way.z, 0.0F, way.x);
			shapes.box(false, new Vector3f(way).mul(hole * 0.9F + reach / 2.0F).add(center), side.mul(0.9F), new Vector3f(0.0F, 0.1F, 0.0F), way.mul(reach / 2.0F), DARK, alpha);
		}
	}

	/** Des cubes projetés depuis un point, qui retombent. */
	private void burst(Vector3f center, float since, int count, float speed, float life, int color, float size, int seed, boolean lit) {
		if (since < 0.0F || since >= life) {
			return;
		}
		for (int i = 0; i < count; i++) {
			float[] random = RANDOM[(i * 3 + seed * 17) % RANDOM.length];
			float age = since / life / (0.6F + 0.4F * random[4]);
			if (age >= 1.0F) {
				continue;
			}
			float angle = Mth.TWO_PI * random[0];
			float out = speed * (0.35F + 0.65F * random[1]) * since;
			float rise = speed * (0.3F + 0.9F * random[2]) * since - speed * since * since;
			Vector3f at = new Vector3f(center.x + Mth.cos(angle) * out, Math.min(ground - 0.5F, center.y - rise), center.z + Mth.sin(angle) * out);
			shapes.cube(lit, at, size * (1.0F - age) * (0.6F + 0.8F * random[3]), since * 6.0F * random[1], random[5] > 0.3F ? color : mix(color, 0xFFFFFF, 0.5F), 1.0F);
		}
	}

	private float wave(float period) {
		return Mth.sin(state.age / 20.0F * Mth.TWO_PI / period);
	}

	private static float step(float time, float from, float to) {
		return Mth.smoothstep(Mth.clamp((time - from) / (to - from), 0.0F, 1.0F));
	}

	private static float easeOut(float way) {
		return 1.0F - (1.0F - way) * (1.0F - way);
	}

	private static int mix(int from, int to, float amount) {
		return ARGB.srgbLerp(Mth.clamp(amount, 0.0F, 1.0F), ARGB.opaque(from), ARGB.opaque(to));
	}
}
