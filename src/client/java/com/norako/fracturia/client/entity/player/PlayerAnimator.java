package com.norako.fracturia.client.entity.player;

import com.norako.fracturia.dimension.sift.knockdown.Knockdown;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4d;
import org.joml.Vector3d;
import org.jspecify.annotations.Nullable;

/**
 * Suit chaque joueur, tick après tick, et passe en douceur d'un mouvement à l'autre. Rien ici ne change sa vitesse ni ce qu'il
 * peut faire : on ne fait que regarder comment il bouge.
 */
public final class PlayerAnimator {
	private static final Map<Player, PlayerAnimator> ALL = new WeakHashMap<>();

	/** Distance parcourue en un cycle de pas, en blocs. */
	private static final double WALK_STRIDE = 2.98;
	private static final double RUN_STRIDE = 2.86;
	private static final double SNEAK_STRIDE = 0.94;
	/** Au-delà, les jambes ne vont pas plus vite, en cycles par tick. */
	private static final double FASTEST_STEPS = 0.16;

	/** Vitesses, en blocs par tick : il marche pour de bon ; il commence à courir ; il court. */
	private static final double WALKING = 0.05;
	private static final double STARTS_RUNNING = 0.225;
	private static final double RUNNING = 0.275;
	/** Plus loin en un tick, ce n'est pas un pas. */
	private static final double LONGEST_STEP = 1.5;

	/** Pesanteur et frottement du jeu, et vitesse d'un saut : ils donnent l'instant d'un saut d'après la vitesse verticale. */
	private static final double GRAVITY = 0.08;
	private static final double DRAG = 0.98;
	private static final double JUMP_SPEED = 0.42;
	private static final double TERMINAL_SPEED = GRAVITY * DRAG / (1 - DRAG);

	/** Une marche ou une pente ne compte pas comme un saut : il faut quitter le sol pendant ces ticks. */
	private static final int LEFT_GROUND_TICKS = 3;
	/** Hauteurs de chute, en blocs : il amortit ; il commence à battre des bras ; il s'écrase. */
	private static final double SOFT_LANDING = 0.9;
	private static final double FLAILING = 2.2;
	private static final double CRASH = 4.0;
	/** Part de bond d'un saut fait en marchant. */
	private static final double WALKING_LEAP = 0.75;

	/** De combien son buste se tourne au plus vers ce qu'il regarde, en degrés. */
	private static final double FARTHEST_TURN = 60;

	/** Immobile depuis tant de secondes, il regarde autour de lui. */
	private static final double BORED = 6.0;

	/** À quel moment d'un cycle de course le pied gauche pousse ; le droit, un demi-cycle plus tard. */
	private static final double PUSH = 0.34;
	/** Plus bas, en blocs, il ne soulève pas de poussière en se recevant. */
	private static final double DUSTY_FALL = 0.4;

	private int lastTick = Integer.MIN_VALUE;
	private final Smooth steps = new Smooth();
	private final Smooth moving = new Smooth();
	private final Smooth running = new Smooth();
	private final Smooth crouching = new Smooth();
	private final Smooth airborne = new Smooth();
	private final Smooth hovering = new Smooth();
	private final Smooth jumpTime = new Smooth();
	private final Smooth fallen = new Smooth();
	private final Smooth landing = new Smooth();
	private final Smooth strength = new Smooth();
	private final Smooth leftBusy = new Smooth();
	private final Smooth rightBusy = new Smooth();
	private final Smooth stillTime = new Smooth();
	private final Smooth landingTime = new Smooth();
	private final PlayerActions actions = new PlayerActions();
	private final HandMotion motion = new HandMotion();
	/** Part de bond, de 0, sur place, à 1, en pleine course : fixée à l'impulsion. */
	private double leap;
	/** Une fois sur deux, il part de l'autre jambe. */
	private boolean otherLeg;
	private double landingDepth;
	private boolean crashed;
	private int airTicks;
	private int hoverTicks;
	/** Il vient d'apparaître : il ne soulève encore rien. */
	private boolean arriving;

	private PlayerAnimator() {
	}

	/** Lit le joueur, et range ce que le modèle doit montrer dans son état de rendu. */
	public static void extract(Player player, AvatarRenderState state, float partialTicks) {
		PlayerAnimator animator = ALL.computeIfAbsent(player, key -> new PlayerAnimator());
		animator.catchUp(player);
		state.setData(SwingTrail.KEY, null);
		state.setData(PlayerRig.KEY, animator.rig(player, state, partialTicks));
		state.setData(FirstPersonHands.KEY, player instanceof LocalPlayer self ? animator.hands(self, partialTicks) : null);
	}

	/** Son bouclier vient d'arrêter un coup. */
	public static void block(Player player) {
		PlayerAnimator animator = ALL.get(player);
		if (animator != null) {
			animator.actions.block();
		}
	}

	/** Le bras avec lequel il lance son trident. */
	static HumanoidArm throwingArm(Player player) {
		PlayerAnimator animator = ALL.get(player);
		HumanoidArm arm = animator == null ? null : animator.actions.throwingArm();
		return arm == null ? player.getMainArm() : arm;
	}

	/** Ses mains telles qu'il les voit en ce moment. */
	static FirstPersonHands seen(LocalPlayer player, float partial) {
		PlayerAnimator animator = ALL.computeIfAbsent(player, key -> new PlayerAnimator());
		animator.catchUp(player);
		return animator.hands(player, partial);
	}

	/** Ce qu'il voit de ses propres mains. */
	private FirstPersonHands hands(LocalPlayer player, float partial) {
		boolean bobs = Minecraft.getInstance().options.bobView().get();
		double step = player.avatarState().getBackwardsInterpolatedWalkDistance(partial);
		double stride = bobs ? player.avatarState().getInterpolatedBob(partial) : 0;
		double ticks = player.tickCount + (double) partial;
		return new FirstPersonHands(actions.ownView(player, partial), Curve.smooth(actions.weight(partial), 0, 1), actions.view(player, partial), actions.recentViews(player, partial), motion,
			motion.sway(false, partial, step, stride, running.at(partial), ticks / 20), motion.sway(true, partial, step, stride, running.at(partial), ticks / 20), ticks,
			(float) actions.raised(partial), (float) actions.shock(partial));
	}

	private void catchUp(Player player) {
		int missed = player.tickCount - lastTick;
		if (missed < 0 || missed > 20) {
			// Il vient d'apparaître : il prend directement la bonne pose.
			arriving = true;
			for (int i = 0; i < 10; i++) {
				tick(player);
			}
			arriving = false;
			landing.set(0);
			strength.set(ours(player) ? 1 : 0);
		} else {
			for (int i = 0; i < missed; i++) {
				tick(player);
			}
		}
		lastTick = player.tickCount;
	}

	private void tick(Player player) {
		double dx = player.getX() - player.xo;
		double dy = player.getY() - player.yo;
		double dz = player.getZ() - player.zo;
		double speed = Math.hypot(dx, dz);
		if (speed > LONGEST_STEP) {
			speed = 0;
		}
		boolean flying = player.getAbilities().flying;
		boolean grounded = player.onGround() || player.isInWater() || player.isPassenger() || player.onClimbable();

		moving.approach(Math.min(1, speed / WALKING), 0.2);
		if (grounded) {
			running.approach(Math.clamp((speed - STARTS_RUNNING) / (RUNNING - STARTS_RUNNING), 0, 1), 0.15);
		} else {
			running.next(running.now);
		}
		crouching.approach(player.isCrouching() && !flying ? 1 : 0, 0.25);
		walk(player, dx, dz, speed, grounded);
		motion.tick(player, dy, grounded, grounded ? fallen.now : 0);
		fly(player, dy, grounded, flying);

		actions.tick(player, fallen.now);
		stillTime.next(moving.now < 0.05 && crouching.now == 0 && airborne.now == 0 && actions.idle() && !player.isUsingItem() ? stillTime.now + 0.05 : 0);
		strength.approach(ours(player) ? 1 : 0, 0.2);
		busy(leftBusy, player, HumanoidArm.LEFT);
		busy(rightBusy, player, HumanoidArm.RIGHT);
	}

	private void busy(Smooth busy, Player player, HumanoidArm arm) {
		boolean vanilla = busy(player, arm);
		busy.approach(vanilla ? 1 : 0, vanilla ? 0.5 : 0.25);
	}

	/** Les pas suivent la distance vraiment parcourue ; en reculant, ils se font à l'envers. */
	private void walk(Player player, double dx, double dz, double speed, boolean grounded) {
		double body = Math.toRadians(player.yBodyRot);
		double forward = -Math.sin(body) * dx + Math.cos(body) * dz;
		double stride = Mth.lerp(crouching.now, Mth.lerp(running.now, WALK_STRIDE, RUN_STRIDE), SNEAK_STRIDE);
		double pace = Math.min(FASTEST_STEPS, speed / stride) * (forward < -0.3 * speed ? -1 : 1);
		if (moving.now == 0) {
			// Il repart toujours du même pied, sans que cela se voie.
			steps.set(0);
		} else {
			double before = steps.now;
			steps.next(before + (grounded ? pace : 0.2 * pace));
			if (running.now > 0.5 && raisesDust(player)) {
				if (Math.floor(before - PUSH) != Math.floor(steps.now - PUSH)) {
					PlayerDust.stride(player, true);
				} else if (Math.floor(before - PUSH - 0.5) != Math.floor(steps.now - PUSH - 0.5)) {
					PlayerDust.stride(player, false);
				}
			}
		}
	}

	private boolean raisesDust(Player player) {
		return !arriving && player.onGround() && !player.isInWater();
	}

	private void fly(Player player, double dy, boolean grounded, boolean flying) {
		landingTime.next(landingTime.now + 0.05);
		if (grounded || flying) {
			if (grounded && airborne.now > 0 && !flying) {
				land();
				if (leap > 0.5) {
					// Ses jambes se sont croisées : il repart du pied qui est devant, le gauche à 0, le droit à un demi.
					steps.set(Math.floor(steps.now) + (otherLeg ? 0 : 0.5));
				}
				if (fallen.now > DUSTY_FALL && raisesDust(player)) {
					PlayerDust.land(player, fallen.now);
				}
			}
			airTicks = 0;
			fallen.next(0);
			airborne.approach(0, 0.6);
		} else {
			airTicks++;
			if (airTicks == 1) {
				leap = Math.max(running.now, WALKING_LEAP * moving.now);
				otherLeg = !otherLeg;
				if (dy > 0.2 && !arriving && !player.isInWater()) {
					PlayerDust.jump(player);
				}
			}
			boolean left = airborne.now > 0 || dy > 0.2 || airTicks >= LEFT_GROUND_TICKS;
			airborne.approach(left ? 1 : 0, 0.6);
			jumpTime.next(0.05 * (1 + Math.max(0, Math.log((dy + TERMINAL_SPEED) / (JUMP_SPEED + TERMINAL_SPEED)) / Math.log(DRAG))));
			fallen.next(fallen.now + Math.max(0, -dy));
			landing.approach(0, 0.4);
		}
		// Un joueur qui vole ne tombe pas : chez les autres, on le devine à sa hauteur qui ne bouge plus.
		hoverTicks = !grounded && Math.abs(dy) < 0.02 ? hoverTicks + 1 : 0;
		hovering.approach(flying || hoverTicks > 4 ? 1 : 0, 0.15);
		if (landing.now > 0) {
			// S'il repart aussitôt, il n'attend pas la fin de la réception.
			boolean over = landingTime.now >= (crashed ? PlayerMotions.CRASH_TIME : PlayerMotions.LANDING_TIME);
			landing.approach(over || moving.now > 0.5 ? 0 : 1, crashed ? 0.12 : 0.25);
		} else {
			landing.next(0);
		}
	}

	private void land() {
		if (fallen.now < SOFT_LANDING) {
			return;
		}
		crashed = fallen.now >= CRASH;
		landingDepth = Math.min(6, 2.5 + 1.45 * fallen.now);
		landingTime.set(0);
		landing.next(crashed ? 1 : 1 - moving.now);
	}

	/** Dans l'eau, sur une échelle, en élytres, sur une monture ou au lit, le jeu garde ses propres animations. */
	private static boolean ours(Player player) {
		return player.isAlive() && !player.isPassenger() && !player.isFallFlying() && !player.isAutoSpinAttack() && !player.isSleeping()
			&& !player.isVisuallySwimming() && !player.hasPose(Pose.SWIMMING) && !(player.isInWater() && !player.onGround())
			&& !(player.onClimbable() && !player.onGround());
	}

	/** Ce bras fait un geste que nous laissons au jeu : manger, boire... */
	private boolean busy(Player player, HumanoidArm arm) {
		return player.isUsingItem() && !actions.drives(arm) && player.getUsedItemHand().asArm(player.getMainArm()) == arm;
	}

	private PlayerRig rig(Player player, AvatarRenderState state, float partial) {
		PlayerPose pose = move(partial, (player.tickCount + (double) partial) / 20);
		float hold = (float) strength.at(partial);
		float gaze = 1.0F;
		Matrix4d leftHeld = null;
		Matrix4d rightHeld = null;
		float ticks = Knockdown.ticks(player, partial);
		GestureFrame gesture = ticks == Knockdown.STANDING ? actions.frame(player, partial) : null;
		if (gesture != null) {
			double weight = Curve.smooth(actions.weight(partial), 0, 1);
			double pitch = state.xRot;
			double yaw = Math.clamp(state.yRot, -FARTHEST_TURN, FARTHEST_TURN);
			state.setData(SwingTrail.KEY, trail(player, state, partial, pose, weight, pitch, yaw));
			pose = gesture.over(pose, weight, still(partial), pitch, yaw);
			leftHeld = actions.holds(HumanoidArm.LEFT) ? weighted(gesture.left(), weight) : null;
			rightHeld = actions.holds(HumanoidArm.RIGHT) ? weighted(gesture.right(), weight) : null;
			if (gesture.through() > 0) {
				Matrix4d spyglass = actions.lookThrough(player, gesture, pose, weight * gesture.through(), state.xRot, state.yRot);
				state.heldOnHead.clear();
				if (gesture.acting() == HumanoidArm.LEFT) {
					leftHeld = weighted(spyglass, weight);
				} else {
					rightHeld = weighted(spyglass, weight);
				}
			}
		}
		if (ticks != Knockdown.STANDING) {
			double time = ticks / 20.0;
			double down = KnockdownMotion.strength(time);
			pose = pose.blend(KnockdownMotion.at(time), down);
			hold = Math.max(hold, (float) down);
			gaze = (float) (1 - down);
			landing.set(0);
			fallen.set(0);
		}
		return PlayerRig.of(pose, state.isCrouching, hold, gaze, (float) leftBusy.at(partial), (float) rightBusy.at(partial), leftHeld, rightHeld);
	}

	/** Ce que son arme vient de balayer, dans le repère du modèle. @param moving son corps, sans le geste */
	private @Nullable SwingTrail trail(Player player, AvatarRenderState state, float partial, PlayerPose moving, double weight, double pitch, double yaw) {
		List<GestureFrame> recent = strength.at(partial) < 1 ? List.of() : actions.recent(player, partial);
		if (recent.isEmpty()) {
			return null;
		}
		HumanoidArm arm = recent.getFirst().acting();
		boolean left = arm == HumanoidArm.LEFT;
		ItemStack item = player.getItemHeldByArm(arm);
		HeldShape shape = HeldShape.of(item, false);
		SwingTrail.Edge edge = SwingTrail.Edge.of(item);
		if (shape == null || edge == null) {
			return null;
		}
		double ground = PlayerRig.ground(state.isCrouching);
		List<GesturePose.Hold> holds = new ArrayList<>();
		for (GestureFrame frame : recent) {
			Matrix4d hand = frame.over(moving, weight, still(partial), pitch, yaw).place()[GestureFrame.elbow(arm).ordinal()]
				.mul(weighted(left ? frame.left() : frame.right(), weight)).translateLocal(0, ground, 0);
			HeldShape.Grip grip = shape.grip(left);
			holds.add(new GesturePose.Hold(hand.transformPosition(new Vector3d(grip.point())), hand.transformDirection(new Vector3d(grip.direction())),
				hand.transformDirection(new Vector3d(grip.edge()))));
		}
		return edge.trail(holds, 1, 1.0 / 16);
	}

	private static Matrix4d weighted(@Nullable Matrix4d shift, double weight) {
		return shift == null ? new Matrix4d() : GestureFrame.blend(null, shift, weight);
	}

	/** À quel point ses jambes sont libres de suivre un geste. */
	private double still(double partial) {
		return (1 - moving.at(partial)) * (1 - crouching.at(partial)) * (1 - airborne.at(partial)) * (1 - landing.at(partial)) * (1 - hovering.at(partial));
	}

	private PlayerPose move(float partial, double time) {
		double cycle = steps.at(partial);
		double pace = moving.at(partial);
		double still = stillTime.at(partial);
		PlayerPose pose = PlayerMotions.idle(still > 0 ? still : time, still > BORED);
		if (pace > 0) {
			pose = pose.blend(PlayerMotions.walk(cycle).blend(PlayerMotions.run(cycle), running.at(partial)), pace);
		}
		double low = Curve.smooth(crouching.at(partial), 0, 1);
		if (low > 0) {
			pose = pose.blend(PlayerMotions.crouch(time).blend(PlayerMotions.sneak(cycle), pace), low);
		}
		double landed = landing.at(partial);
		if (landed > 0) {
			double since = landingTime.at(partial);
			pose = pose.blend(crashed ? PlayerMotions.crash(since) : PlayerMotions.land(since, landingDepth), landed);
		}
		double air = airborne.at(partial);
		if (air > 0) {
			double jump = jumpTime.at(partial);
			PlayerPose up = PlayerMotions.jump(jump).blend(PlayerMotions.leap(jump), leap);
			if (otherLeg) {
				up = up.mirror();
			}
			pose = pose.blend(up.blend(PlayerMotions.fall(time), Curve.smooth(fallen.at(partial), FLAILING, CRASH)), air);
		}
		double hover = hovering.at(partial);
		if (hover > 0) {
			pose = pose.blend(PlayerMotions.idle(time, false).blend(PlayerMotions.jump(PlayerMotions.JUMP_TIME), 0.6), hover);
		}
		return pose;
	}
}
