package com.norako.fracturia.dimension.sift.entity.humbler_burrower;

import com.norako.fracturia.dimension.sift.entity.humbler_mite.HumblerMite;
import com.norako.fracturia.registry.FracturiaAttachments;
import com.norako.fracturia.registry.FracturiaEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;

/** Les Mites qu'un Humbler Burrower projette de son dos. */
final class BurrowerMites {
	/** Combien de ses Mites vivent autour de lui, au plus. */
	static final int MAX_ALIVE = 5;
	private static final double COUNT_RANGE = 32.0;

	/** Elles partent l'une après l'autre, à partir de ce moment de l'animation. */
	private static final int FIRST_SHOT = 17;
	private static final int SHOT_INTERVAL = 4;

	private static final double BACK_HEIGHT = 2.0;
	private static final double UP = 0.55;
	private static final double OUT = 0.24;

	private BurrowerMites() {
	}

	/** Combien il peut encore en projeter. */
	static int room(HumblerBurrower burrower) {
		int alive = burrower.level().getEntitiesOfClass(HumblerMite.class, burrower.getBoundingBox().inflate(COUNT_RANGE),
			mite -> mite.isAlive() && mite.hasAttached(FracturiaAttachments.SUMMONED_AT)).size();
		return Math.max(0, MAX_ALIVE - alive);
	}

	/** Lance la Mite prévue à cet instant, s'il y en a une et s'il reste de la place. */
	static void tick(ServerLevel level, HumblerBurrower burrower, int actionTicks) {
		int since = actionTicks - FIRST_SHOT;
		if (since >= 0 && since % SHOT_INTERVAL == 0 && since / SHOT_INTERVAL < MAX_ALIVE && room(burrower) > 0) {
			launch(level, burrower, since / SHOT_INTERVAL);
		}
	}

	private static void launch(ServerLevel level, HumblerBurrower burrower, int index) {
		HumblerMite mite = FracturiaEntities.HUMBLER_MITE.create(level, EntitySpawnReason.MOB_SUMMONED);
		if (mite == null) {
			return;
		}
		// Une à gauche, une à droite, de plus en plus vers l'arrière
		float angle = burrower.yBodyRot + (index % 2 == 0 ? 1 : -1) * (35.0F + 28.0F * index);
		Vec3 out = Vec3.directionFromRotation(0.0F, angle);
		mite.snapTo(burrower.getX(), burrower.getY() + BACK_HEIGHT, burrower.getZ(), angle, 0.0F);
		if (!level.noCollision(mite)) {
			mite.snapTo(burrower.getX(), burrower.getY(), burrower.getZ(), angle, 0.0F);
		}
		mite.finalizeSpawn(level, level.getCurrentDifficultyAt(mite.blockPosition()), EntitySpawnReason.MOB_SUMMONED, null);
		mite.setAttached(FracturiaAttachments.SUMMONED_AT, level.getGameTime());
		mite.setTarget(burrower.getTarget());
		double reach = OUT * Mth.randomBetween(level.getRandom(), 0.8F, 1.3F);
		mite.setDeltaMovement(out.x * reach, UP, out.z * reach);
		level.addFreshEntity(mite);
		level.sendParticles(ParticleTypes.POOF, mite.getX(), mite.getY(), mite.getZ(), 6, 0.2, 0.1, 0.2, 0.05);
		burrower.playSound(SoundEvents.PUFFER_FISH_BLOW_OUT, 1.5F, 0.9F + 0.08F * index);
	}
}
