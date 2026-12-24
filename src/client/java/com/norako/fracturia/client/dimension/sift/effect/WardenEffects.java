package com.norako.fracturia.client.dimension.sift.effect;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.client.dimension.sift.effect.WardenSkeleton.Spot;
import com.norako.fracturia.client.dimension.sift.entity.WardenMotion;
import com.norako.fracturia.dimension.sift.entity.WardenMove;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.WardenRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * Les effets visuels des attaques du Warden. Tout se déduit du temps écoulé depuis le début du mouvement :
 * rien n'est envoyé par le serveur. Les instants sont en ticks, ceux des animations.
 */
public final class WardenEffects {
	private static final RenderStateDataKey<ShakenGround> GROUND = RenderStateDataKey.create(() -> "fracturia:warden_ground");

	private static final RenderType CLAW = glowing("griffe");
	private static final RenderType RING = glowing("anneau");
	private static final RenderType SHARDS = glowing("eclats");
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
			if (motion.move() == WardenMove.SLAM && ticks >= SLAM_HIT) {
				Vec3 impact = feet.add(Vec3.directionFromRotation(0.0F, state.bodyRot).scale(SLAM_DISTANCE));
				ground = ShakenGround.scan(level, impact, feet, 6);
			} else if (motion.move() == WardenMove.SURFACE || motion.move() == WardenMove.BURROW && ticks >= 14.0F) {
				ground = ShakenGround.scan(level, feet, feet, 4);
			}
		}
		state.setData(GROUND, ground);
	}

	public static void submit(WardenRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		WardenMotion motion = state.getDataOrDefault(WardenMotion.KEY, WardenMotion.NONE);
		if (motion.move() == null) {
			return;
		}
		new Scene(state, pose, collector, camera, motion.move(), motion.seconds(), state.getData(GROUND)).draw();
	}

	private static Identifier texture(String name) {
		return Fracturia.id("textures/entity/sift/warden_effects/" + name + ".png");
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
		WardenMove move, float seconds, @Nullable ShakenGround ground) {

		void draw() {
			float ticks = seconds * 20.0F;
			switch (move) {
				case STRIKE_RIGHT, STRIKE_LEFT -> {
					trails();
					Spot claw = move == WardenMove.STRIKE_RIGHT ? Spot.RIGHT_CLAW : Spot.LEFT_CLAW;
					shards(ticks - STRIKE_HIT, at(STRIKE_HIT, claw), 8, 0.16F, 0.16F);
				}
				case SWEEP -> {
					trails();
					shards(ticks - SWEEP_FIRST, at(SWEEP_FIRST, Spot.RIGHT_CLAW).setComponent(1, 0.1F), 14, 0.2F, 0.26F);
					shards(ticks - SWEEP_SECOND, at(SWEEP_SECOND, Spot.LEFT_CLAW).setComponent(1, 0.1F), 14, 0.2F, 0.26F);
				}
				case SLAM -> slam(ticks - SLAM_HIT);
				case SCREAM -> scream(ticks);
				case SONIC_BOOM -> sonicBoom(ticks);
				case STUN -> stun(ticks);
				case BURROW -> burrow(ticks);
				case SURFACE -> surface(ticks);
			}
		}

		private void slam(float since) {
			trails();
			if (ground == null || since < 0.0F) {
				return;
			}
			// L'onde du serveur : 1,8 bloc à l'impact, puis 0,55 bloc par tick.
			ShakenGround.Wave wave = new ShakenGround.Wave(since, 1.8F, 0.55F, 6.2F, 0.7F);
			ground.crack(pose, collector, SLAM_CRACK[Math.min(3, (int) (since / 1.5F))], SLAM_CRACK_SIZE, state.bodyRot, fade(since, 16.0F, 25.0F), wave);
			ground.jump(pose, collector, wave);
			shards(since, new Vector3f(0.0F, 0.1F, (float) -SLAM_DISTANCE), 34, 0.3F, 0.42F);
		}

		private void scream(float ticks) {
			Vector3f mouth = at(ticks, Spot.MOUTH);
			for (int start = SCREAM_START; start < SCREAM_END; start += 3) {
				float age = (ticks - start) / 12.0F;
				if (age <= 0.0F || age >= 1.0F) {
					continue;
				}
				float out = age * (1.5F - 0.5F * age);
				float alpha = Math.min(1.0F, (1.0F - age) * 1.8F);
				inFront(new Vector3f(mouth.x, mouth.y, mouth.z - 0.3F - 4.8F * out), 0.0F, RING, brush -> brush.square(0.6F + 3.6F * out, 0.0F, 1.0F, alpha));
			}
		}

		private void sonicBoom(float ticks) {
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

		private void stun(float ticks) {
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

		private void burrow(float ticks) {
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

		private void surface(float ticks) {
			float since = ticks - SURFACE_BURST;
			if (ground != null) {
				ShakenGround.Wave wave = new ShakenGround.Wave(since, 0.6F, 0.6F, 3.6F, 1.1F);
				// La fissure annonce l'endroit avant qu'il ne jaillisse.
				ground.crack(pose, collector, BURROW_CRACK[Mth.clamp((int) (ticks / 3.0F), 0, 3)], BURROW_CRACK_SIZE, state.bodyRot, fade(ticks, 34.0F, 47.0F), wave);
				ground.jump(pose, collector, wave);
			}
			shards(since, new Vector3f(0.0F, 0.1F, 0.0F), 40, 0.22F, 0.62F);
			for (int i = 0; i < 22; i++) {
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

		private void trails() {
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
			return WardenSkeleton.find(move, ticks / 20.0F, spot);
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
