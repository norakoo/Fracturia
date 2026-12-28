package com.norako.fracturia.dimension.sift.entity.monarch;

import com.norako.fracturia.dimension.sift.entity.scavenger.Scavenger;
import com.norako.fracturia.dimension.sift.entity.stalker.Stalker;
import com.norako.fracturia.registry.FracturiaAttachments;
import com.norako.fracturia.registry.FracturiaEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Les Sculkers que le Monarch appelle en hurlant : deux Stalkers et deux Scavengers, qui sortent de flaques de sculk autour de lui. */
final class MonarchSummons {
	private static final List<EntityType<? extends Mob>> CALLED = List.of(
		FracturiaEntities.STALKER, FracturiaEntities.SCAVENGER, FracturiaEntities.STALKER, FracturiaEntities.SCAVENGER);
	private static final double COUNT_RANGE = 56.0;

	/** Les flaques s'ouvrent l'une après l'autre après le cri, et leur Sculker en sort un peu plus tard. */
	private static final int FIRST_POOL = 3;
	private static final int POOL_INTERVAL = 3;
	private static final int POOL_TO_ARRIVAL = 6;
	private static final float POOL_RADIUS = 1.0F;

	/** Distances essayées l'une après l'autre, jusqu'à trouver un sol. */
	private static final double[] DISTANCES = {4.5, 3.5, 5.5, 2.5};
	private static final int SEARCH = 5;

	private MonarchSummons() {
	}

	/** Il n'en appelle pas d'autres tant qu'il en reste un seul. */
	static boolean canCall(Monarch monarch) {
		return monarch.level().getEntitiesOfClass(Mob.class, monarch.getBoundingBox().inflate(COUNT_RANGE),
			mob -> (mob instanceof Stalker || mob instanceof Scavenger) && mob.isAlive() && mob.hasAttached(FracturiaAttachments.SUMMONED_AT)).isEmpty();
	}

	/** @param ticks temps écoulé depuis le cri */
	static void tick(ServerLevel level, Monarch monarch, int ticks) {
		for (int i = 0; i < CALLED.size(); i++) {
			int opening = FIRST_POOL + i * POOL_INTERVAL;
			if (ticks < opening || ticks > opening + POOL_TO_ARRIVAL) {
				continue;
			}
			Vec3 pool = pool(level, monarch, i);
			if (ticks == opening) {
				level.playSound(null, pool.x, pool.y, pool.z, SoundEvents.SCULK_CATALYST_BLOOM, monarch.getSoundSource(), 2.0F, 0.6F);
			}
			swirl(level, pool, ticks - opening);
			if (ticks == opening + POOL_TO_ARRIVAL) {
				call(level, monarch, CALLED.get(i), pool);
			}
		}
	}

	private static void swirl(ServerLevel level, Vec3 pool, int ticks) {
		BlockParticleOption sculk = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SCULK.defaultBlockState());
		for (int i = 0; i < 6; i++) {
			float angle = i * Mth.TWO_PI / 6.0F + ticks * 0.4F;
			level.sendParticles(ParticleTypes.SCULK_CHARGE_POP, pool.x + Mth.cos(angle) * POOL_RADIUS, pool.y + 0.1, pool.z + Mth.sin(angle) * POOL_RADIUS, 1, 0.0, 0.0, 0.0, 0.0);
		}
		level.sendParticles(sculk, pool.x, pool.y + 0.1, pool.z, 8, 0.5, 0.05, 0.5, 0.0);
	}

	/** Au même endroit à chaque tick : le Monarch ne bouge pas pendant son cri. */
	private static Vec3 pool(ServerLevel level, Monarch monarch, int index) {
		float angle = monarch.yBodyRot * Mth.DEG_TO_RAD + Mth.PI / 4.0F + index * Mth.HALF_PI;
		for (double distance : DISTANCES) {
			double x = monarch.getX() + Mth.cos(angle) * distance;
			double z = monarch.getZ() + Mth.sin(angle) * distance;
			for (int i = 0; i <= 2 * SEARCH; i++) {
				// Le sol le plus proche de sa hauteur d'abord : 0, -1, 1, -2, 2...
				BlockPos pos = BlockPos.containing(x, monarch.getY() + (i % 2 == 0 ? i / 2 : -(i + 1) / 2), z);
				if (isOpen(level, pos) && isOpen(level, pos.above()) && level.getBlockState(pos.below()).isCollisionShapeFullBlock(level, pos.below())) {
					return new Vec3(x, pos.getY(), z);
				}
			}
		}
		return monarch.position();
	}

	private static boolean isOpen(ServerLevel level, BlockPos pos) {
		return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
	}

	private static void call(ServerLevel level, Monarch monarch, EntityType<? extends Mob> type, Vec3 pool) {
		Mob sculker = type.create(level, EntitySpawnReason.MOB_SUMMONED);
		if (sculker == null) {
			return;
		}
		sculker.snapTo(pool.x, pool.y, pool.z, monarch.yBodyRot, 0.0F);
		if (!level.noCollision(sculker)) {
			sculker.snapTo(monarch.getX(), monarch.getY(), monarch.getZ(), monarch.yBodyRot, 0.0F);
		}
		sculker.finalizeSpawn(level, level.getCurrentDifficultyAt(sculker.blockPosition()), EntitySpawnReason.MOB_SUMMONED, null);
		sculker.setAttached(FracturiaAttachments.SUMMONED_AT, level.getGameTime());
		sculker.setTarget(monarch.getTarget());
		sculker.setDeltaMovement(0.0, 0.4, 0.0);
		level.addFreshEntity(sculker);
		sculker.playSound(SoundEvents.EVOKER_FANGS_ATTACK, 1.0F, 0.7F);
	}
}
