package com.norako.fracturia.dimension.sift.entity.humbler_imago;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** Les décisions d'un Humbler Imago : qui il vise, quand il tourne, et quelle attaque il lance. */
final class ImagoBrain {
	private static final double SIGHT_RANGE = 52.0;
	private static final int LOOK_INTERVAL = 10;
	/** Il se met à tourner au-delà du premier angle, et s'arrête sous le second. */
	private static final float START_TURNING = 20.0F;
	private static final float STOP_TURNING = 4.0F;
	private static final float MAX_HEAD_TURN = 55.0F;
	private static final float HEAD_SPEED = 6.0F;

	/** Angle le plus grand sous lequel chaque attaque peut toucher. */
	private static final float IMPACT_ANGLE = 66.0F;
	private static final float SWEEP_ANGLE = 55.0F;
	private static final float MYRIAD_ANGLE = 14.0F;

	private static final int FIRST_ATTACK = 25;
	/** Pause entre deux attaques, avant puis après la moitié de sa vie. */
	private static final int CALM_REST = 32;
	private static final int ANGRY_REST = 18;
	private static final int SPRAY_REST = 420;
	private static final int FIRST_SPRAY = 160;
	private static final int MYRIAD_REST = 560;
	private static final float FLICK_CHANCE = 0.38F;

	/** Sans personne en vue pendant ce temps, il se soigne. */
	private static final int LONELY_TICKS = 200;
	private static final float HEAL = 2.0F;

	private final HumblerImago imago;
	private ServerPlayer target;
	private int rest = FIRST_ATTACK;
	private int sprayRest = FIRST_SPRAY;
	private int myriadRest;
	private int lonely;

	ImagoBrain(HumblerImago imago) {
		this.imago = imago;
	}

	ServerPlayer target() {
		return target;
	}

	void tick() {
		if (target == null || !isPrey(target) || imago.tickCount % LOOK_INTERVAL == 0) {
			target = (ServerPlayer) imago.level().getNearestPlayer(imago.getX(), imago.getY(), imago.getZ(), SIGHT_RANGE, entity -> entity instanceof ServerPlayer player && isPrey(player));
		}
		sprayRest--;
		myriadRest--;
		HumblerImagoAction action = imago.action();
		if (target == null) {
			beAlone();
			return;
		}
		lonely = 0;
		float angle = angleTo(target);
		boolean free = action == HumblerImagoAction.NONE;
		imago.lookAside(free ? Mth.clamp(angle, -MAX_HEAD_TURN, MAX_HEAD_TURN) : 0.0F, HEAD_SPEED);
		if (!free) {
			imago.turn(0, 0.0F);
			return;
		}
		boolean turning = Mth.abs(angle) > (imago.turning() != 0 ? STOP_TURNING : START_TURNING);
		imago.turn(turning ? Mth.sign(angle) : 0, Mth.abs(angle));
		if (--rest <= 0 && attack(angle)) {
			rest = imago.getPhase() > 0 ? ANGRY_REST : CALM_REST;
		}
	}

	private void beAlone() {
		imago.turn(0, 0.0F);
		imago.lookAside(0.0F, HEAD_SPEED);
		if (++lonely > LONELY_TICKS && imago.action() == HumblerImagoAction.NONE) {
			imago.heal(HEAL);
		}
	}

	private boolean isPrey(ServerPlayer player) {
		return player.isAlive() && !player.isSpectator() && !player.isCreative() && player.level() == imago.level() && player.distanceToSqr(imago) < SIGHT_RANGE * SIGHT_RANGE;
	}

	/** De combien il devrait tourner pour lui faire face, positif vers sa droite. */
	private float angleTo(ServerPlayer player) {
		Vec3 way = player.position().subtract(imago.position());
		return Mth.wrapDegrees((float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F - imago.yBodyRot);
	}

	/** Vrai s'il a lancé une attaque : sinon il continue de se tourner. */
	private boolean attack(float angle) {
		float away = Mth.abs(angle);
		RandomSource random = imago.getRandom();
		if (imago.getPhase() > 0 && myriadRest <= 0) {
			if (away < MYRIAD_ANGLE) {
				myriadRest = MYRIAD_REST;
				imago.begin(HumblerImagoAction.MYRIAD_STOMPS, 0);
				return true;
			}
			return false;
		}
		if (sprayRest <= 0 && away < SWEEP_ANGLE) {
			sprayRest = SPRAY_REST;
			return aim(HumblerImagoAction.TOXIC_SPRAY, angle);
		}
		if (away < SWEEP_ANGLE && random.nextFloat() < FLICK_CHANCE) {
			return aim(HumblerImagoAction.FLICK, angle);
		}
		return away < IMPACT_ANGLE && aim(HumblerImagoAction.LIMB_IMPACT, angle);
	}

	private boolean aim(HumblerImagoAction action, float angle) {
		imago.begin(action, ImagoAim.best(action, angle, target.position().subtract(imago.position()).horizontalDistance()));
		return true;
	}
}
