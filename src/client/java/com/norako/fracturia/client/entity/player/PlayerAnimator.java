package com.norako.fracturia.client.entity.player;

import com.norako.fracturia.dimension.sift.knockdown.Knockdown;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;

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

	/** Immobile depuis tant de secondes, il regarde autour de lui. */
	private static final double BORED = 6.0;

	/** Ce qui change en douceur entre deux ticks. */
	private static final class Smooth {
		private double before;
		private double now;

		void next(double value) {
			before = now;
			now = value;
		}

		/** Va vers cette valeur sans dépasser cette vitesse. */
		void approach(double value, double step) {
			next(now + Math.clamp(value - now, -step, step));
		}

		void set(double value) {
			before = now = value;
		}

		double at(double partial) {
			return before + (now - before) * partial;
		}
	}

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
	/** Part de bond, de 0, sur place, à 1, en pleine course : fixée à l'impulsion. */
	private double leap;
	private double landingDepth;
	private boolean crashed;
	private int airTicks;
	private int hoverTicks;

	private PlayerAnimator() {
	}

	/** Lit le joueur, et range ce que le modèle doit montrer dans son état de rendu. */
	public static void extract(Player player, AvatarRenderState state, float partialTicks) {
		PlayerAnimator animator = ALL.computeIfAbsent(player, key -> new PlayerAnimator());
		animator.catchUp(player);
		state.setData(PlayerRig.KEY, animator.rig(player, state, partialTicks));
	}

	private void catchUp(Player player) {
		int missed = player.tickCount - lastTick;
		if (missed < 0 || missed > 20) {
			// Il vient d'apparaître : il prend directement la bonne pose.
			for (int i = 0; i < 10; i++) {
				tick(player);
			}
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
		fly(dy, grounded, flying);

		stillTime.next(moving.now < 0.05 && crouching.now == 0 && airborne.now == 0 && !player.isSwinging() && !player.isUsingItem() ? stillTime.now + 0.05 : 0);
		strength.approach(ours(player) ? 1 : 0, 0.2);
		leftBusy.approach(busy(player, HumanoidArm.LEFT) ? 1 : 0, busy(player, HumanoidArm.LEFT) ? 0.5 : 0.25);
		rightBusy.approach(busy(player, HumanoidArm.RIGHT) ? 1 : 0, busy(player, HumanoidArm.RIGHT) ? 0.5 : 0.25);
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
			steps.next(steps.now + (grounded ? pace : 0.2 * pace));
		}
	}

	private void fly(double dy, boolean grounded, boolean flying) {
		landingTime.next(landingTime.now + 0.05);
		if (grounded || flying) {
			if (grounded && airborne.now > 0 && !flying) {
				land();
			}
			airTicks = 0;
			fallen.next(0);
			airborne.approach(0, 0.6);
		} else {
			airTicks++;
			if (airTicks == 1) {
				leap = running.now;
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

	/** Ce bras fait un geste : frapper, tirer, parer, manger... */
	private static boolean busy(Player player, HumanoidArm arm) {
		LivingEntity.SwingDescription swing = player.getCurrentSwing();
		if (swing != null && swing.hand().asArm(player.getMainArm()) == arm) {
			return true;
		}
		if (player.isUsingItem()) {
			ItemStack item = player.getUseItem();
			boolean both = switch (item.getUseAnimation()) {
				case BOW, CROSSBOW -> true;
				default -> false;
			};
			return both || player.getUsedItemHand().asArm(player.getMainArm()) == arm;
		}
		return holdsLoadedCrossbow(player, InteractionHand.MAIN_HAND) || holdsLoadedCrossbow(player, InteractionHand.OFF_HAND);
	}

	private static boolean holdsLoadedCrossbow(Player player, InteractionHand hand) {
		ItemStack item = player.getItemInHand(hand);
		return item.getItem() instanceof CrossbowItem && CrossbowItem.isCharged(item);
	}

	private PlayerRig rig(Player player, AvatarRenderState state, float partial) {
		PlayerPose pose = move(partial, (player.tickCount + (double) partial) / 20);
		float swing = state.swingAnimation;
		if (swing > 0.0F && state.currentSwing != null) {
			// Le buste accompagne le coup, comme dans le jeu.
			double twist = Math.sin(Math.sqrt(swing) * 2 * Math.PI) * 11.5 * (state.currentSwing.hand().asArm(state.mainArm) == HumanoidArm.LEFT ? -1 : 1);
			pose.get(PlayerJoint.CHEST).mul(PlayerPose.rotation(0, twist, 0));
		}

		float hold = (float) strength.at(partial);
		float gaze = 1.0F;
		float ticks = Knockdown.ticks(player, partial);
		if (ticks != Knockdown.STANDING) {
			double time = ticks / 20.0;
			double down = KnockdownMotion.strength(time);
			pose = pose.blend(KnockdownMotion.at(time), down);
			hold = Math.max(hold, (float) down);
			gaze = (float) (1 - down);
			landing.set(0);
			fallen.set(0);
		}
		return PlayerRig.of(pose, state.isCrouching, hold, gaze, (float) leftBusy.at(partial), (float) rightBusy.at(partial));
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
			pose = pose.blend(up.blend(PlayerMotions.fall(time), Curve.smooth(fallen.at(partial), FLAILING, CRASH)), air);
		}
		double hover = hovering.at(partial);
		if (hover > 0) {
			pose = pose.blend(PlayerMotions.idle(time, false).blend(PlayerMotions.jump(PlayerMotions.JUMP_TIME), 0.6), hover);
		}
		return pose;
	}
}
