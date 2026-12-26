package com.norako.fracturia.client.dimension.end.entity.enderman;

import com.norako.fracturia.corruption.revival.CorruptionRevival;
import com.norako.fracturia.dimension.end.entity.enderman.EndermanAction;
import com.norako.fracturia.dimension.end.entity.enderman.EndermanTeleport;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.DoubleFunction;
import net.minecraft.client.renderer.entity.state.EndermanRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** Choisit le mouvement de chaque Enderman, et se souvient de ce qu'il montrait pour laisser une silhouette à chaque saut. */
public final class EndermanAnimator {
	private static final Map<Enderman, EndermanAnimator> ALL = new WeakHashMap<>();

	private static final double GHOST_TIME = 0.24;
	private static final double FLASH_TIME = 0.04;
	private static final int MAX_GHOSTS = 6;

	/** Vitesses, en blocs par tick, où il commence à marcher et où il s'arrête. */
	private static final double START_WALKING = 0.03;
	private static final double STOP_WALKING = 0.012;
	/** Plus loin en un tick, ce n'est pas un pas. */
	private static final double LONGEST_STEP = 1.0;

	/** Téléportation, en secondes : il clignote entre les deux endroits, file en un trait, puis réapparaît. */
	private static final double[] FLICKER = {0.04, 0.09, 0.13};
	private static final double VANISHED = 0.26;
	private static final double ARRIVED = 0.4;

	/** Sa tête saute vers ce qu'il regarde dès qu'elle en est à plus de tant de degrés. */
	private static final float LOOK_JUMP = 14.0F;

	/** Le bloc qu'il ramasse ou pose, dans l'animation, est à cette distance devant lui. */
	private static final double BLOCK_DISTANCE = 21.0;
	/** Quand il se baisse et quand il se relève, en secondes. */
	private static final double GRAB_BENT = 0.25;
	private static final double GRAB_RISE = 1.35;
	private static final double PLACE_BENT = 0.5;
	private static final double PLACE_RISE = 1.3;

	/**
	 * Un mouvement à un instant donné.
	 *
	 * @param look à quel point la tête suit ce qu'il regarde
	 */
	private record Shot(Object clip, long jump, DoubleFunction<EndermanPose> motion, double time, float look, @Nullable Vec3 at) {
		static Shot of(JerkyMotion motion, double time, float look) {
			return new Shot(motion, motion.jump(time), motion::at, time, look, null);
		}
	}

	private record Trace(Vec3 at, Matrix4f[] parts, boolean carrying, double born, int seed) {
	}

	private final List<Trace> traces = new ArrayList<>();
	private int lastTick = Integer.MIN_VALUE;
	private double distance;
	private double step;
	private double speed;
	private boolean moving;
	private int lastHurtTime;
	private double hurtAt = -10;

	private @Nullable Object lastClip;
	private long lastJump;
	private double lastSeen = -10;
	private double jumpedAt = -10;
	private float jumpSize;
	private float yaw;
	private float pitch;
	private @Nullable Trace last;

	private EndermanAnimator() {
	}

	/** Lit l'Enderman, et range ce qu'il faut dessiner dans son état de rendu. */
	public static void extract(Enderman enderman, EndermanRenderState state, float partialTicks) {
		ALL.computeIfAbsent(enderman, key -> new EndermanAnimator()).update(enderman, state, partialTicks);
	}

	private void update(Enderman enderman, EndermanRenderState state, float partialTicks) {
		double now = (enderman.level().getGameTime() + (double) partialTicks) / 20;
		if (now < lastSeen - 1) {
			lastSeen = hurtAt = jumpedAt = now - 10;
		}
		boolean known = now - lastSeen < 0.3;
		follow(enderman, now);

		if (enderman.isDeadOrDying()) {
			// Le bloc tombe au sol, sous forme d'objet, dès qu'il meurt.
			state.carriedBlock.clear();
		}
		boolean carrying = !state.carriedBlock.isEmpty();
		Shot shot = choose(enderman, state, partialTicks, now);
		turn(enderman, state, shot);
		Vec3 at = shot.at != null ? shot.at : new Vec3(state.x, state.y, state.z);
		boolean jumped = !shot.clip.equals(lastClip) || shot.jump != lastJump;
		if (jumped || Math.abs(Mth.wrapDegrees(state.yRot - yaw)) > LOOK_JUMP || Math.abs(state.xRot - pitch) > LOOK_JUMP) {
			yaw = state.yRot;
			pitch = state.xRot;
			jumped = true;
		}
		if (jumped && known && last != null) {
			traces.add(new Trace(last.at, last.parts, last.carrying, now, last.seed + 1));
			if (traces.size() > MAX_GHOSTS) {
				traces.removeFirst();
			}
		}
		if (!known) {
			traces.clear();
		}
		EndermanSnaps.play(enderman, known ? lastClip : null, lastJump, shot.clip, shot.jump);
		traces.removeIf(trace -> now - trace.born >= GHOST_TIME);

		EndermanPose pose = shot.motion.apply(shot.time);
		look(pose, state, shot.look);
		reachBlock(enderman, state, pose, shot);
		if (carrying && !placesBlock(shot)) {
			EndermanGestures.keepBlock(pose, clawSide(shot));
		}
		if (shot.clip == EndermanMotions.CLAW_RIGHT || shot.clip == EndermanMotions.CLAW_LEFT) {
			pose.keepFeetAboveGround();
		}

		Matrix4f[] parts = pose.matrices(toWorld(state));
		if (jumped && known && last != null) {
			jumpedAt = now;
			jumpSize = (float) Curve.smooth(headOf(at, parts).distanceTo(headOf(last.at, last.parts)) * 16, 1.5, 6);
		}
		last = new Trace(at, parts, carrying, now, last == null ? enderman.getId() : last.seed + (jumped ? 1 : 0));
		lastClip = shot.clip;
		lastJump = shot.jump;
		lastSeen = now;

		state.x = at.x;
		state.y = at.y;
		state.z = at.z;
		// Il tremblait sur place quand il était en colère : ses saccades le remplacent.
		state.isCreepy = false;
		if (enderman.isDeadOrDying()) {
			// Sans cela, il basculerait sur le côté, tout rouge, comme les autres créatures.
			state.deathTime = 0.0F;
			state.hasRedOverlay = enderman.deathTime < 7;
		}
		state.setData(EndermanView.KEY, new EndermanView(pose, parts, ghosts(now), jumpSize * (float) Math.max(0, 1 - (now - jumpedAt) / FLASH_TIME), claw(shot)));
	}

	private static Vec3 headOf(Vec3 at, Matrix4f[] parts) {
		Vector3f head = parts[EndermanPart.HEAD.ordinal()].transformPosition(new Vector3f(0, -4, 0));
		return at.add(head.x / 16, head.y / 16, head.z / 16);
	}

	/** Une fois par tick : le chemin parcouru et les coups reçus. */
	private void follow(Enderman enderman, double now) {
		if (enderman.tickCount == lastTick) {
			return;
		}
		distance += step;
		lastTick = enderman.tickCount;
		step = enderman.isPassenger() ? 0 : Math.hypot(enderman.getX() - enderman.xOld, enderman.getZ() - enderman.zOld);
		if (step > LONGEST_STEP) {
			step = 0;
		}
		speed += (step - speed) * 0.5;
		moving = speed > (moving ? STOP_WALKING : START_WALKING);
		if (enderman.hurtTime > lastHurtTime) {
			hurtAt = now;
		}
		lastHurtTime = enderman.hurtTime;
	}

	private Shot choose(Enderman enderman, EndermanRenderState state, float partialTicks, double now) {
		if (enderman.isDeadOrDying()) {
			double time = (enderman.deathTime + partialTicks) / 20.0;
			return new Shot(EndermanMotions.DEATH, EndermanMotions.DEATH.jump(time), EndermanAnimator::die, time, 0, null);
		}
		double calm = now + enderman.getId() * 1.37;
		if (CorruptionRevival.isReviving(enderman)) {
			return new Shot(EndermanGestures.CALM, 0, EndermanGestures.CALM::at, 0, 0, null);
		}

		EndermanTeleport teleport = EndermanTeleport.of(enderman);
		double sinceTeleport = teleport == null ? 100 : Math.max(0, now - teleport.time() / 20.0);
		if (teleport != null && sinceTeleport < ARRIVED) {
			return teleporting(teleport, sinceTeleport, calm, new Vec3(state.x, state.y, state.z));
		}

		EndermanAction action = EndermanAction.of(enderman);
		if (action != null) {
			double time = Math.max(0, now - action.start() / 20.0);
			// Quand il se remet en route, la fin du mouvement laisse la place à la marche.
			double shownWhole = action.move().isClaw() ? 0.55 : action.move().helpless() / 20.0;
			if (time < shownWhole || !moving && time < action.move().duration() / 20.0) {
				return switch (action.move()) {
					case RAGE -> Shot.of(EndermanMotions.RAGE, time, 0.5F);
					case CLAW_RIGHT -> Shot.of(EndermanMotions.CLAW_RIGHT, time, 0.3F);
					case CLAW_LEFT -> Shot.of(EndermanMotions.CLAW_LEFT, time, 0.3F);
					case GRAB -> Shot.of(EndermanMotions.GRAB, time, 0);
					case PLACE -> Shot.of(EndermanMotions.PLACE, time, 0);
				};
			}
		}

		double sinceHurt = now - hurtAt;
		if (sinceHurt < (moving ? 0.42 : EndermanGestures.HURT_TIME)) {
			return Shot.of(EndermanMotions.HURT, sinceHurt, 0.4F);
		}

		double pixels = (distance + step * partialTicks) * 16 / state.scale;
		if (!state.carriedBlock.isEmpty()) {
			return moving ? Shot.of(EndermanMotions.CARRY, pixels / EndermanMotions.WALK_SPEED, 0.5F) : Shot.of(EndermanMotions.GAZE, calm, 0.3F);
		}
		if (moving) {
			return state.isCreepy ? Shot.of(EndermanMotions.RUN, pixels / EndermanMotions.RUN_SPEED, 0.8F)
				: Shot.of(EndermanMotions.WALK, pixels / EndermanMotions.WALK_SPEED, 1);
		}
		if (state.isCreepy) {
			return Shot.of(EndermanMotions.GUARD, calm, 1);
		}
		return sinceTeleport < EndermanGestures.ARRIVE_TIME + 0.1 ? Shot.of(EndermanMotions.ARRIVE, sinceTeleport - 0.1, 0.4F) : Shot.of(EndermanMotions.CALM, calm, 1);
	}

	/** À la fin, il se referme en un fil. */
	private static EndermanPose die(double time) {
		return EndermanMotions.DEATH.at(time).thread(Curve.smooth(time, 2.2, EndermanGestures.DEATH_TIME));
	}

	private static Shot teleporting(EndermanTeleport teleport, double time, double calm, Vec3 current) {
		Vec3 there = current.distanceToSqr(teleport.to()) < 4 ? current : teleport.to();
		if (time < FLICKER[2]) {
			int flash = time < FLICKER[0] ? 0 : time < FLICKER[1] ? 1 : 2;
			return new Shot("flicker", flash, EndermanGestures.CALM::at, calm, 0, flash == 1 ? teleport.from() : there);
		}
		if (time < VANISHED) {
			double progress = (time - FLICKER[2]) / (VANISHED - FLICKER[2]);
			return new Shot("vanish", 0, EndermanGestures::vanish, 0.2 + progress * (EndermanGestures.VANISH_TIME - 0.2), 0, teleport.from());
		}
		return new Shot("arrive", 0, EndermanGestures::arrive, (time - VANISHED) / (ARRIVED - VANISHED) * 0.3, 0, there);
	}

	/** Le jeu fait glisser et pivoter le corps lentement : ici, il est à sa place et tourné vers son bloc ou sa cible dès le début du geste. */
	private static void turn(Enderman enderman, EndermanRenderState state, Shot shot) {
		EndermanAction action = EndermanAction.of(enderman);
		if (shot.clip == EndermanMotions.GRAB && action != null && action.spot().isPresent()) {
			Vec3 spot = action.spot().get();
			state.x = spot.x;
			state.y = spot.y;
			state.z = spot.z;
		}
		if ((shot.clip == EndermanMotions.GRAB || shot.clip == EndermanMotions.PLACE) && action != null && action.block().isPresent()) {
			Vec3 block = Vec3.atCenterOf(action.block().get());
			state.bodyRot = (float) (Mth.atan2(block.z - state.z, block.x - state.x) * Mth.RAD_TO_DEG) - 90.0F;
			state.yRot = 0;
			state.xRot = 0;
		} else if (shot.clip == EndermanMotions.RAGE) {
			state.bodyRot += state.yRot;
			state.yRot = 0;
		}
	}

	/** Les iris glissent d'abord vers ce qu'il regarde ; la tête, elle, y saute d'un coup. */
	private void look(EndermanPose pose, EndermanRenderState state, float amount) {
		if (amount <= 0) {
			return;
		}
		double[] neck = pose.get(EndermanPart.NECK);
		neck[EndermanPose.YAW] += yaw * amount;
		neck[EndermanPose.PITCH] += pitch * amount;
		double slide = -Mth.wrapDegrees(state.yRot - yaw) / LOOK_JUMP;
		for (EndermanPart iris : new EndermanPart[]{EndermanPart.LEFT_IRIS, EndermanPart.RIGHT_IRIS}) {
			double[] values = pose.get(iris);
			values[EndermanPose.X] = Math.clamp(values[EndermanPose.X] + slide, -1, 1);
		}
	}

	/** Ce mouvement place lui-même le bloc entre ses mains. S'il n'a pas pu le poser, il se relève avec. */
	private static boolean placesBlock(Shot shot) {
		return shot.clip == EndermanMotions.GRAB || shot.clip == EndermanMotions.CARRY || shot.clip == EndermanMotions.GAZE
			|| shot.clip == EndermanMotions.PLACE && shot.time < PLACE_RISE;
	}

	/** Penché sur le vrai bloc, ou sur sa future place : le corps avance ou recule, le temps du geste, pour que ses mains y soient. */
	private static void reachBlock(Enderman enderman, EndermanRenderState state, EndermanPose pose, Shot shot) {
		EndermanAction action = EndermanAction.of(enderman);
		boolean bent = shot.clip == EndermanMotions.GRAB && shot.time >= GRAB_BENT && shot.time < GRAB_RISE
			|| shot.clip == EndermanMotions.PLACE && shot.time >= PLACE_BENT && shot.time < PLACE_RISE;
		if (bent && action != null && action.block().isPresent()) {
			double away = Vec3.atCenterOf(action.block().get()).subtract(state.x, state.y, state.z).horizontalDistance() * 16 / enderman.getScale();
			pose.get(EndermanPart.ROOT)[EndermanPose.Z] -= away - BLOCK_DISTANCE;
			// Déjà droit par rapport au monde : on ne le voit pas pivoter quand le vrai bloc prend sa place.
			EndermanPlacing.spinBlock(pose, Math.round(state.bodyRot / 90.0F) * 90.0F - state.bodyRot);
		}
	}

	/** Les mêmes transformations que le jeu, mais en pixels et autour des pieds de l'Enderman. */
	private static Matrix4f toWorld(EndermanRenderState state) {
		return new Matrix4f().rotateY((180.0F - state.bodyRot) * Mth.DEG_TO_RAD).scale(state.scale).scale(-1.0F, -1.0F, 1.0F).translate(0.0F, -24.016F, 0.0F);
	}

	private List<EndermanView.Ghost> ghosts(double now) {
		List<EndermanView.Ghost> ghosts = new ArrayList<>(traces.size());
		for (Trace trace : traces) {
			float fade = (float) Math.pow(1 - (now - trace.born) / GHOST_TIME, 1.4);
			ghosts.add(new EndermanView.Ghost(trace.at, trace.parts, trace.carrying, fade, trace.seed));
		}
		return ghosts;
	}

	/** Le bras qui frappe : 1 le droit, -1 le gauche, 0 aucun. */
	private static int clawSide(Shot shot) {
		return shot.clip == EndermanMotions.CLAW_RIGHT ? 1 : shot.clip == EndermanMotions.CLAW_LEFT ? -1 : 0;
	}

	private static float claw(Shot shot) {
		return shot.time < 0.22 ? 0 : clawSide(shot) * (float) (1 - Curve.smooth(shot.time, 0.27, 0.46));
	}

	/** Tout ce que ses effets peuvent couvrir, pour qu'ils restent visibles même s'il sort de l'écran. */
	public static AABB cullingBox(Enderman enderman, AABB box) {
		EndermanTeleport teleport = EndermanTeleport.of(enderman);
		if (teleport != null && enderman.level().getGameTime() - teleport.time() < 12) {
			AABB body = enderman.getBoundingBox().move(enderman.position().scale(-1));
			box = box.minmax(body.move(teleport.from())).minmax(body.move(teleport.to()));
		}
		return box.inflate(1.5);
	}
}
