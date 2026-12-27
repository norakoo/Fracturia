package com.norako.fracturia.dimension.sift.entity.trapper;

import com.norako.fracturia.dimension.sift.entity.SiftCreature;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Les huit piliers d'un même Pillar Summon. Ensemble, ils ne blessent quelqu'un que deux fois au plus. */
final class PillarCircle {
	/** Distance entre les piliers et le centre, en blocs. */
	static final float RADIUS = 2.5F;
	private static final int PILLARS = 8;
	/** Temps entre l'arrivée du premier pilier et la première explosion, en ticks. */
	private static final int FUSE = 55;

	private static final float DAMAGE = 6.0F;
	private static final double BLAST_RANGE = 2.5;
	private static final int MAX_HITS = 2;
	private static final double PUSH = 0.35;

	/** Un pilier cherche le sol un peu au-dessus de la cible, puis jusqu'à cette profondeur. */
	private static final double[] STARTS = {0.2, 1.2, 2.2};
	private static final double DEPTH = 4.0;

	private final Trapper trapper;
	private final Map<UUID, Integer> hits = new HashMap<>();

	private PillarCircle(Trapper trapper) {
		this.trapper = trapper;
	}

	/** Là où il n'y a pas de sol, ou un mur, il manque un pilier. */
	static void summon(ServerLevel level, Trapper trapper, Vec3 center) {
		PillarCircle circle = new PillarCircle(trapper);
		for (int i = 0; i < PILLARS; i++) {
			float angle = Mth.TWO_PI * (i + 0.5F) / PILLARS;
			Vec3 at = ground(level, trapper, center.add(Mth.cos(angle) * RADIUS, 0.0, Mth.sin(angle) * RADIUS));
			if (at != null) {
				// Ils sortent puis explosent dans le désordre, à quelques ticks d'écart
				int delay = 1 + i * 3 % PILLARS / 2;
				int fuse = FUSE + i * 5 % PILLARS * 2 / 3;
				level.addFreshEntity(new MagicPillar(level, circle, at, angle, delay, fuse));
			}
		}
	}

	private static @Nullable Vec3 ground(ServerLevel level, Trapper trapper, Vec3 at) {
		for (double start : STARTS) {
			Vec3 from = at.add(0.0, start, 0.0);
			BlockPos pos = BlockPos.containing(from);
			if (level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
				BlockHitResult hit = level.clip(new ClipContext(from, from.add(0.0, -DEPTH, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, trapper));
				return hit.getType() == HitResult.Type.BLOCK ? hit.getLocation() : null;
			}
		}
		return null;
	}

	boolean isAbandoned() {
		return !trapper.isAlive();
	}

	/** Un pilier explose : il blesse tout ce qui l'entoure, sauf les créatures du Sift, et ne casse aucun bloc. */
	void explode(ServerLevel level, MagicPillar pillar) {
		DamageSource blast = level.damageSources().explosion(pillar, trapper);
		AABB around = pillar.getBoundingBox().inflate(BLAST_RANGE);
		for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, around, victim -> reaches(pillar, victim))) {
			int already = hits.getOrDefault(victim.getUUID(), 0);
			if (already >= MAX_HITS) {
				continue;
			}
			if (already > 0) {
				// Sinon, la protection qui suit un coup annulerait toujours la deuxième explosion
				victim.damageCooldownTime = 0;
			}
			if (victim.hurtServer(level, blast, DAMAGE)) {
				hits.put(victim.getUUID(), already + 1);
				Vec3 away = pillar.position().vectorTo(victim.position()).multiply(1.0, 0.0, 1.0).normalize().scale(PUSH);
				victim.push(away.x, 0.2, away.z);
				victim.syncVelocity = true;
			}
		}
	}

	private static boolean reaches(MagicPillar pillar, LivingEntity victim) {
		if (victim instanceof SiftCreature || !victim.isAlive() || victim.isSpectator()) {
			return false;
		}
		Vec3 heart = pillar.position().add(0.0, 1.0, 0.0);
		return victim.getBoundingBox().distanceToSqr(heart) <= BLAST_RANGE * BLAST_RANGE && victim.hasLineOfSight(pillar);
	}
}
