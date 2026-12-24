package com.norako.fracturia.client.dimension.sift.entity.warden.effect;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.client.dimension.sift.entity.warden.SiftWardenAnimations;
import com.norako.fracturia.client.dimension.sift.entity.warden.WardenAttackAnimations;
import com.norako.fracturia.client.dimension.sift.entity.warden.WardenLifeAnimations;
import com.norako.fracturia.client.dimension.sift.entity.warden.WardenMotion;
import com.norako.fracturia.client.dimension.sift.entity.warden.effect.WardenSkeleton.Spot;
import com.norako.fracturia.dimension.sift.entity.warden.WardenAction;
import com.norako.fracturia.dimension.sift.entity.warden.WardenDeath;
import com.norako.fracturia.dimension.sift.entity.warden.WardenEmergence;
import com.norako.fracturia.dimension.sift.entity.warden.WardenMove;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.WardenRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * Les effets visuels du Warden : attaques, apparition, reniflement et mort. Tout se déduit du temps écoulé depuis le début du mouvement :
 * rien n'est envoyé par le serveur. Les instants sont en ticks, ceux des animations.
 */
public final class WardenEffects {
	private static final RenderStateDataKey<ShakenGround> GROUND = RenderStateDataKey.create(() -> "fracturia:warden_ground");

	private static final RenderType CLAW = glowing("griffe");
	private static final RenderType RING = glowing("anneau");
	private static final RenderType SHARDS = glowing("eclats");
	private static final RenderType SCENT = glowing("odeur");
	private static final RenderType RIBBON = glowing("ruban");
	private static final RenderType HALO = glowing("halo");
	private static final Identifier[] SLAM_CRACK = frames("fissure_onde");
	private static final Identifier[] BURROW_CRACK = frames("fissure_terrier");
	private static final RenderType[] SOUL = new RenderType[11];

	private static final int SLAM_CRACK_SIZE = 176;
	private static final int BURROW_CRACK_SIZE = 112;
	private static final int SLAM_HIT = 19;
	private static final double SLAM_DISTANCE = 2.3;
	private static final int SWEEP_FIRST = 10;
	private static final int SWEEP_SECOND = 20;
	private static final int STRIKE_HIT = 9;
	private static final int SCREAM_START = 15;
	private static final int SCREAM_END = 40;
	private static final int SONIC_SHOT = 34;
	private static final int DIVE = 50;
	private static final int SURFACE_BURST = 12;
	private static final int ROAR_START = 30;
	private static final int ROAR_END = 60;
	/** Où son corps s'écrase quand il meurt, devant ses pieds. */
	private static final double FALL_DISTANCE = 1.2;
	private static final int LAST_BEAT = 35;
	private static final int[] DEATH_BEATS = {1, 8, 14, 20, 24, 28, 30, 33};
	/** Ses mains frappent le sol, puis il s'arrache à la terre. */
	private static final int FIRST_HAND = 26;
	private static final int SECOND_HAND = 38;
	private static final int UPROOTED = 64;
	/** À gauche, à droite, puis en l'air. */
	private static final int[] SNIFFS = {11, 37, 60};

	private static final Map<WardenMove, ClawTrail[]> TRAILS = new EnumMap<>(WardenMove.class);

	static {
		for (int i = 0; i < SOUL.length; i++) {
			SOUL[i] = RenderTypes.eyes(Identifier.withDefaultNamespace("textures/particle/sculk_soul_" + i + ".png"));
		}
	}

	private WardenEffects() {
	}

	/** Regarde le sol autour du Warden quand un effet en a besoin. Après {@link WardenMotion#extract}. */
	public static void extract(Warden warden, WardenRenderState state) {
		WardenMotion motion = state.getDataOrDefault(WardenMotion.KEY, WardenMotion.NONE);
		float ticks = motion.seconds() * 20.0F;
		ShakenGround ground = null;
		if (warden.level() instanceof ClientLevel level) {
			Vec3 feet = new Vec3(state.x, state.y, state.z);
			Vec3 front = Vec3.directionFromRotation(0.0F, state.bodyRot);
			if (motion.move() == WardenMove.SLAM && ticks >= SLAM_HIT) {
				ground = ShakenGround.scan(level, feet.add(front.scale(SLAM_DISTANCE)), feet, 6);
			} else if (motion.move() == WardenMove.SURFACE || motion.move() == WardenMove.BURROW && ticks >= 14.0F) {
				ground = ShakenGround.scan(level, feet, feet, 4);
			} else if (motion.dead() && ticks >= WardenDeath.FALL) {
				ground = ShakenGround.scan(level, feet.add(front.scale(FALL_DISTANCE)), feet, 5);
			} else if (state.emergeAnimationState.isStarted()) {
				ground = ShakenGround.scan(level, feet, feet, 6);
			}
		}
		state.setData(GROUND, ground);
	}

	/** Vrai si ses effets débordent de lui en ce moment. */
	public static boolean isActive(Warden warden) {
		return WardenAction.of(warden) != null || warden.isDeadOrDying()
			|| warden.hasPose(Pose.EMERGING) || warden.hasPose(Pose.SNIFFING) || warden.hasPose(Pose.ROARING);
	}

	public static void submit(WardenRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		WardenMotion motion = state.getDataOrDefault(WardenMotion.KEY, WardenMotion.NONE);
		if (motion.dead()) {
			scene(state, pose, collector, camera, WardenLifeAnimations.DEATH, motion.seconds()).death();
		} else if (motion.move() != null) {
			scene(state, pose, collector, camera, WardenSkeleton.animation(motion.move()), motion.seconds()).attack(motion.move());
		} else if (state.emergeAnimationState.isStarted()) {
			scene(state, pose, collector, camera, SiftWardenAnimations.EMERGE, seconds(state.emergeAnimationState, state)).emergence();
		} else if (state.sniffAnimationState.isStarted()) {
			scene(state, pose, collector, camera, WardenLifeAnimations.SNIFF, seconds(state.sniffAnimationState, state)).sniff();
		} else if (state.roarAnimationState.isStarted()) {
			scene(state, pose, collector, camera, WardenAttackAnimations.ROAR, seconds(state.roarAnimationState, state)).scream(ROAR_START, ROAR_END);
		}
	}

	private static Scene scene(WardenRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera, AnimationDefinition animation, float seconds) {
		return new Scene(state, pose, collector, camera, animation, seconds, seconds * 20.0F, state.getData(GROUND));
	}

	private static float seconds(AnimationState animation, WardenRenderState state) {
		return animation.getTimeInMillis(state.ageInTicks) / 1000.0F;
	}

	private static Identifier texture(String name) {
		return Fracturia.id("textures/entity/sift/warden/effects/" + name + ".png");
	}

	private static RenderType glowing(String name) {
		return RenderTypes.eyes(texture(name));
	}

	private static Identifier[] frames(String name) {
		Identifier[] frames = new Identifier[4];
		for (int i = 0; i < frames.length; i++) {
			frames[i] = texture(name + "_" + i);
		}
		return frames;
	}

	/** Les effets d'un Warden pour une image. */
	private record Scene(WardenRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera,
		AnimationDefinition animation, float seconds, float ticks, @Nullable ShakenGround ground) {

		void attack(WardenMove move) {
			switch (move) {
				case STRIKE_RIGHT, STRIKE_LEFT -> {
					trails(move);
					Spot claw = move == WardenMove.STRIKE_RIGHT ? Spot.RIGHT_CLAW : Spot.LEFT_CLAW;
					shards(ticks - STRIKE_HIT, at(STRIKE_HIT, claw), 8, 0.16F, 0.16F);
				}
				case SWEEP -> {
					trails(move);
					shards(ticks - SWEEP_FIRST, onGround(at(SWEEP_FIRST, Spot.RIGHT_CLAW)), 14, 0.2F, 0.26F);
					shards(ticks - SWEEP_SECOND, onGround(at(SWEEP_SECOND, Spot.LEFT_CLAW)), 14, 0.2F, 0.26F);
				}
				case SLAM -> {
					trails(move);
					slam(ticks - SLAM_HIT);
				}
				case SCREAM -> scream(SCREAM_START, SCREAM_END);
				case SONIC_BOOM -> sonicBoom();
				case STUN -> stun();
				case BURROW -> burrow();
				case SURFACE -> surface();
			}
		}

		private void slam(float since) {
			if (ground == null || since < 0.0F) {
				return;
			}
			// L'onde du serveur : 1,8 bloc à l'impact, puis 0,55 bloc par tick.
			ShakenGround.Wave wave = new ShakenGround.Wave(since, 1.8F, 0.55F, 6.2F, 0.7F);
			ground.crack(pose, collector, SLAM_CRACK[Math.min(3, (int) (since / 1.5F))], SLAM_CRACK_SIZE, state.bodyRot, fade(since, 16.0F, 25.0F), wave);
			ground.jump(pose, collector, wave);
			shards(since, new Vector3f(0.0F, 0.1F, (float) -SLAM_DISTANCE), 34, 0.3F, 0.42F);
		}

		void scream(int first, int last) {
			Vector3f mouth = at(ticks, Spot.MOUTH);
			for (int start = first; start < last; start += 3) {
				float age = (ticks - start) / 12.0F;
				if (age <= 0.0F || age >= 1.0F) {
					continue;
				}
				float out = age * (1.5F - 0.5F * age);
				float alpha = Math.min(1.0F, (1.0F - age) * 1.8F);
				inFront(new Vector3f(mouth.x, mouth.y, mouth.z - 0.3F - 4.8F * out), 0.0F, RING, brush -> brush.square(0.6F + 3.6F * out, 0.0F, 1.0F, alpha));
			}
		}

		private void sonicBoom() {
			Vector3f heart = at(ticks, Spot.HEART);
			if (ticks < SONIC_SHOT) {
				float charge = Mth.clamp(ticks / SONIC_SHOT, 0.0F, 1.0F);
				halo(heart, 0.8F + 1.5F * charge + 0.6F * state.heartAnimation, Math.min(1.0F, ticks / 6.0F));
				// Des âmes tournent autour de lui et finissent dans son cœur.
				for (int i = 0; i < 18; i++) {
					float start = 2.0F + 22.0F * random(i, 0);
					float age = (ticks - start) / (SONIC_SHOT - 1.0F - start);
					if (age <= 0.0F || age >= 1.0F) {
						continue;
					}
					float distance = (1.0F - age * age) * (2.2F + 1.6F * random(i, 1));
					float angle = Mth.TWO_PI * random(i, 2) + age * 3.5F;
					float height = Mth.lerp(age * age, 0.2F + 3.0F * random(i, 3), heart.y);
					soul(new Vector3f(heart.x + distance * Mth.cos(angle), height, heart.z - 0.15F - distance * Math.abs(Mth.sin(angle)) * 0.9F), i, ticks,
						0.45F, Math.min(1.0F, age * 5.0F));
				}
				return;
			}
			float since = ticks - SONIC_SHOT;
			if (since >= 14.0F) {
				return;
			}
			float alpha = fade(since, 5.0F, 14.0F);
			halo(heart, 2.6F * (1.0F - since / 14.0F), alpha);
			frame(() -> {
				pose.translate(heart.x, heart.y, heart.z);
				pose.rotateDegrees(Axis.YP, -state.yRot);
				pose.rotateDegrees(Axis.XP, -state.xRot);
				collector.submitCustomGeometry(pose, RIBBON, (last, buffer) -> spiral(new EffectBrush(last, buffer), since, alpha));
				for (int i = 0; i < 5; i++) {
					float age = (since - i * 0.8F) / 9.0F;
					if (age > 0.0F && age < 1.0F) {
						pose.pushPose();
						pose.translate(0.0F, 0.0F, -0.6F - 2.8F * i);
						float size = 0.8F + 2.2F * age;
						float ringAlpha = 1.0F - age;
						collector.submitCustomGeometry(pose, RING, (last, buffer) -> new EffectBrush(last, buffer).square(size, 0.0F, 1.0F, ringAlpha));
						pose.popPose();
					}
				}
			});
		}

		/** Un ruban qui tourne autour du rayon et le parcourt en 4 ticks. */
		private static void spiral(EffectBrush brush, float since, float alpha) {
			float length = Math.min(16.0F, 1.0F + since * 4.0F);
			float step = 0.1F;
			float radius = 0.45F + 0.05F * since;
			for (float z = 0.0F; z < length; z += step) {
				float a = z * 3.6F - since * 0.7F;
				float b = a + step * 3.6F;
				float width = 0.14F;
				brush.quad(
					new Vector3f(radius * Mth.cos(a), radius * Mth.sin(a), -z - width), new Vector3f(radius * Mth.cos(b), radius * Mth.sin(b), -z - step - width),
					new Vector3f(radius * Mth.cos(b), radius * Mth.sin(b), -z - step + width), new Vector3f(radius * Mth.cos(a), radius * Mth.sin(a), -z + width),
					0.0F, 1.0F, 0.0F, 1.0F, alpha);
			}
		}

		private void stun() {
			float alpha = Mth.clamp(ticks / 4.0F, 0.0F, 1.0F) * fade(ticks, 96.0F, 108.0F);
			if (alpha <= 0.0F) {
				return;
			}
			Vector3f heart = at(ticks, Spot.HEART);
			// Son cœur bat lentement et montre où frapper.
			float beat = Math.max(0.0F, Mth.sin((ticks - 24.0F) * Mth.TWO_PI / 25.0F));
			halo(heart, 1.3F + 0.8F * beat, alpha);
			for (int i = 0; i < 30; i++) {
				float age = (ticks - 2.0F - i * 3.2F) / 26.0F;
				if (age <= 0.0F || age >= 1.0F) {
					continue;
				}
				Vector3f from = at(2.0F + i * 3.2F, Spot.HEART);
				float angle = Mth.TWO_PI * random(i, 0) + age * 2.0F;
				float spread = 0.2F + 0.7F * age;
				soul(new Vector3f(from.x + spread * Mth.cos(angle), from.y + 2.6F * age, from.z - 0.2F + spread * Mth.sin(angle)), i, ticks, 0.5F,
					Math.min(1.0F, (1.0F - age) * 2.0F));
			}
		}

		private void burrow() {
			if (ground == null) {
				return;
			}
			int frame = Mth.clamp((int) ((ticks - 14.0F) / 10.0F), 0, 3);
			float since = ticks - DIVE - 12.0F;
			ShakenGround.Wave wave = new ShakenGround.Wave(since, 0.8F, 0.6F, 3.2F, 0.5F);
			ground.crack(pose, collector, BURROW_CRACK[frame], BURROW_CRACK_SIZE, state.bodyRot, fade(ticks, 80.0F, 98.0F), wave);
			ground.jump(pose, collector, wave);
			shards(since, new Vector3f(0.0F, 0.1F, 0.0F), 22, 0.16F, 0.42F);
		}

		private void surface() {
			float since = ticks - SURFACE_BURST;
			if (ground != null) {
				ShakenGround.Wave wave = new ShakenGround.Wave(since, 0.6F, 0.6F, 3.6F, 1.1F);
				// La fissure annonce l'endroit avant qu'il ne jaillisse.
				ground.crack(pose, collector, BURROW_CRACK[Mth.clamp((int) (ticks / 3.0F), 0, 3)], BURROW_CRACK_SIZE, state.bodyRot, fade(ticks, 34.0F, 47.0F), wave);
				ground.jump(pose, collector, wave);
			}
			shards(since, new Vector3f(0.0F, 0.1F, 0.0F), 40, 0.22F, 0.62F);
			geyser(since, 22);
		}

		/** Son cœur s'emballe et éclate, il s'écroule, puis toutes ses âmes s'envolent pendant que le sol le reprend. */
		void death() {
			Vector3f heart = at(ticks, Spot.HEART);
			if (ticks < LAST_BEAT) {
				float beat = 0.0F;
				for (int start : DEATH_BEATS) {
					if (ticks >= start) {
						beat = 1.0F - Math.min(1.0F, (ticks - start) / 6.0F);
					}
				}
				halo(heart, 0.9F + 1.4F * ticks / LAST_BEAT + 1.1F * beat, 0.5F + 0.5F * beat);
			}
			float burst = (ticks - LAST_BEAT) / 9.0F;
			if (burst > 0.0F && burst < 1.0F) {
				halo(heart, 2.4F + 3.0F * burst, 1.0F - burst);
				facing(heart, 0.0F, RING, brush -> brush.square(0.5F + 6.0F * burst, 0.0F, 1.0F, 1.0F - burst));
			}
			shards(ticks - LAST_BEAT, at(LAST_BEAT, Spot.HEART), 36, 0.2F, 0.34F);

			float since = ticks - WardenDeath.FALL;
			if (ground != null && since >= 0.0F) {
				ShakenGround.Wave wave = new ShakenGround.Wave(since, 1.0F, 0.6F, 4.6F, 0.6F);
				// La fissure s'ouvre à la chute, puis se referme sur lui.
				int frame = Math.min((int) (since / 1.5F), (int) ((WardenDeath.DURATION - ticks) / 7.0F));
				ground.crack(pose, collector, BURROW_CRACK[Mth.clamp(frame, 0, 3)], BURROW_CRACK_SIZE, state.bodyRot, fade(ticks, 96.0F, 104.0F), wave);
				ground.jump(pose, collector, wave);
			}
			shards(since, new Vector3f(0.0F, 0.1F, (float) -FALL_DISTANCE), 24, 0.26F, 0.36F);
			for (int i = 0; i < 46; i++) {
				float age = (since - 2.0F - 24.0F * random(i, 4)) / (18.0F + 8.0F * random(i, 5));
				if (age <= 0.0F || age >= 1.0F) {
					continue;
				}
				// Elles partent de tout son corps et montent en tournant.
				float along = -2.4F + 2.6F * random(i, 1);
				float angle = Mth.TWO_PI * random(i, 0) + age * 3.0F;
				float spread = 0.5F + 0.7F * age;
				soul(new Vector3f(spread * Mth.cos(angle), 0.3F + 4.8F * age * age + 0.8F * age, along * (1.0F - age) - age + spread * Mth.sin(angle)), i, ticks,
					0.5F + 0.25F * random(i, 2), Math.min(1.0F, (1.0F - age) * 2.0F));
			}
		}

		/** Le sol se fend à chaque main qui sort, éclate quand il s'arrache, puis le cri. */
		void emergence() {
			if (ground != null) {
				float since = ticks - UPROOTED;
				ShakenGround.Wave wave = since >= 0.0F
					? new ShakenGround.Wave(since, 1.0F, 0.6F, 6.0F, 0.8F)
					: new ShakenGround.Wave(ticks - (ticks < SECOND_HAND ? FIRST_HAND : SECOND_HAND), 0.6F, 0.6F, 2.6F, 0.35F);
				int frame = ticks < FIRST_HAND ? 0 : ticks < SECOND_HAND ? 1 : ticks < UPROOTED ? 2 : 3;
				float alpha = Mth.clamp(ticks / 12.0F, 0.0F, 1.0F) * fade(ticks, 126.0F, 143.0F);
				ground.crack(pose, collector, SLAM_CRACK[frame], SLAM_CRACK_SIZE, state.bodyRot, alpha, wave);
				ground.jump(pose, collector, wave);
			}
			shards(ticks - FIRST_HAND, onGround(at(FIRST_HAND, Spot.RIGHT_CLAW)), 14, 0.16F, 0.36F);
			shards(ticks - SECOND_HAND, onGround(at(SECOND_HAND, Spot.LEFT_CLAW)), 14, 0.16F, 0.36F);
			shards(ticks - UPROOTED, new Vector3f(0.0F, 0.1F, 0.0F), 44, 0.26F, 0.6F);
			geyser(ticks - UPROOTED, 30);
			scream(WardenEmergence.ROAR_START, WardenEmergence.ROAR_END - 8);
		}

		/** À chaque reniflement, des odeurs filent vers son museau et une onde part au sol. */
		void sniff() {
			for (int n = 0; n < SNIFFS.length; n++) {
				float since = ticks - SNIFFS[n];
				if (since <= 0.0F || since >= 24.0F) {
					continue;
				}
				Vector3f mouth = at(ticks, Spot.MOUTH);
				Vector3f ahead = at(SNIFFS[n] + 4.0F, Spot.AHEAD);
				for (int i = 0; i < 16; i++) {
					int seed = i + 16 * n;
					float age = (since - 9.0F * random(seed, 0)) / 12.0F;
					if (age <= 0.0F || age >= 1.0F) {
						continue;
					}
					Vector3f from = new Vector3f(ahead).add(2.4F * (random(seed, 1) - 0.5F), 2.0F * (random(seed, 2) - 0.5F), 2.4F * (random(seed, 3) - 0.5F));
					Vector3f spot = from.lerp(mouth, age * age);
					float sway = 0.25F * (1.0F - age) * Mth.sin(ticks * 0.6F + seed);
					float u = (seed % 4) / 4.0F;
					facing(spot.add(0.0F, sway, 0.0F), 0.0F, SCENT, brush -> brush.square(0.42F, u, u + 0.25F, Math.min(1.0F, Math.min(age * 5.0F, (1.0F - age) * 6.0F))));
				}
				float echo = since / 24.0F;
				frame(() -> {
					pose.translate(0.0F, 0.06F, 0.0F);
					pose.rotateDegrees(Axis.XP, -90.0F);
					collector.submitCustomGeometry(pose, RING, (last, buffer) -> new EffectBrush(last, buffer).square(1.0F + 11.0F * echo, 0.0F, 1.0F, 0.8F * (1.0F - echo)));
				});
			}
		}

		/** Une gerbe d'âmes. */
		private void geyser(float since, int count) {
			for (int i = 0; i < count; i++) {
				float age = (since - 5.0F * random(i, 4)) / (14.0F + 8.0F * random(i, 5));
				if (age <= 0.0F || age >= 1.0F) {
					continue;
				}
				float angle = Mth.TWO_PI * random(i, 0) + age * 2.5F;
				float spread = 0.5F + 1.1F * random(i, 1) * age;
				float height = (2.5F + 2.0F * random(i, 2)) * (1.0F - (1.0F - age) * (1.0F - age));
				soul(new Vector3f(spread * Mth.cos(angle), height, spread * Mth.sin(angle)), i, ticks, 0.55F, Math.min(1.0F, (1.0F - age) * 2.0F));
			}
		}

		private static Vector3f onGround(Vector3f spot) {
			return spot.setComponent(1, 0.1F);
		}

		private void trails(WardenMove move) {
			ClawTrail[] trails = TRAILS.computeIfAbsent(move, Scene::createTrails);
			frame(() -> collector.submitCustomGeometry(pose, CLAW, (last, buffer) -> {
				EffectBrush brush = new EffectBrush(last, buffer);
				for (ClawTrail trail : trails) {
					trail.draw(brush, seconds);
				}
			}));
		}

		/** Seules les mains qui frappent laissent une traînée. */
		private static ClawTrail[] createTrails(WardenMove move) {
			return switch (move) {
				case STRIKE_RIGHT -> new ClawTrail[] {new ClawTrail(move, true, 5, 14)};
				case STRIKE_LEFT -> new ClawTrail[] {new ClawTrail(move, false, 5, 14)};
				case SWEEP -> new ClawTrail[] {new ClawTrail(move, true, 5, 14), new ClawTrail(move, false, 15, 25)};
				case SLAM -> new ClawTrail[] {new ClawTrail(move, true, 12, 20), new ClawTrail(move, false, 12, 20)};
				default -> new ClawTrail[0];
			};
		}

		/** Des morceaux de Sculk projetés depuis un point, qui retombent. Vitesses en blocs par tick. */
		private void shards(float since, Vector3f from, int count, float side, float up) {
			if (since <= 0.0F || since > 24.0F) {
				return;
			}
			for (int i = 0; i < count; i++) {
				float angle = Mth.TWO_PI * random(i, 6);
				float push = side * (0.3F + 0.7F * random(i, 7));
				float lift = up * (0.4F + 0.6F * random(i, 8));
				float height = from.y + lift * since - 0.03F * since * since;
				if (height < 0.0F) {
					continue;
				}
				float size = 0.2F + 0.14F * random(i, 9);
				float u = (i % 4) / 4.0F;
				facing(new Vector3f(from.x + push * since * Mth.cos(angle), height, from.z + push * since * Mth.sin(angle)), since * 25.0F * (random(i, 10) - 0.5F),
					SHARDS, brush -> brush.square(size, u, u + 0.25F, 1.0F));
			}
		}

		private void soul(Vector3f spot, int index, float ticks, float size, float alpha) {
			facing(spot, 0.0F, SOUL[(int) (ticks * 0.6F + index * 3) % SOUL.length], brush -> brush.square(size, 0.0F, 1.0F, alpha));
		}

		private void halo(Vector3f spot, float size, float alpha) {
			// Un peu vers la caméra, pour ne pas s'enfoncer dans la poitrine.
			facing(new Vector3f(spot.x, spot.y, spot.z - 0.25F), 0.0F, HALO, brush -> brush.square(size, 0.0F, 1.0F, alpha));
		}

		private Vector3f at(float ticks, Spot spot) {
			return WardenSkeleton.find(animation, ticks / 20.0F, spot);
		}

		/** Face à la caméra. */
		private void facing(Vector3f spot, float roll, RenderType type, Consumer<EffectBrush> drawing) {
			Vector3f turned = spot.rotateY((180.0F - state.bodyRot) * Mth.DEG_TO_RAD, new Vector3f());
			pose.pushPose();
			pose.scale(state.scale, state.scale, state.scale);
			pose.translate(turned.x, turned.y, turned.z);
			pose.rotate(camera.orientation);
			pose.rotateDegrees(Axis.ZP, roll);
			collector.submitCustomGeometry(pose, type, (last, buffer) -> drawing.accept(new EffectBrush(last, buffer)));
			pose.popPose();
		}

		/** Face à la direction où regarde le Warden. */
		private void inFront(Vector3f spot, float roll, RenderType type, Consumer<EffectBrush> drawing) {
			frame(() -> {
				pose.translate(spot.x, spot.y, spot.z);
				pose.rotateDegrees(Axis.ZP, roll);
				collector.submitCustomGeometry(pose, type, (last, buffer) -> drawing.accept(new EffectBrush(last, buffer)));
			});
		}

		/** Le repère de {@link WardenSkeleton}, tourné comme le Warden. */
		private void frame(Runnable drawing) {
			pose.pushPose();
			pose.scale(state.scale, state.scale, state.scale);
			pose.rotateDegrees(Axis.YP, 180.0F - state.bodyRot);
			drawing.run();
			pose.popPose();
		}

		private static float fade(float ticks, float from, float to) {
			return Mth.clamp((to - ticks) / (to - from), 0.0F, 1.0F);
		}

		/** Toujours le même nombre entre 0 et 1 pour un même couple. */
		private static float random(int index, int salt) {
			return Mth.frac(Mth.sin(index * 12.9898F + salt * 78.233F) * 437.5453F);
		}
	}
}
