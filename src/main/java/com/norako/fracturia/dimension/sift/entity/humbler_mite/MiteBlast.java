package com.norako.fracturia.dimension.sift.entity.humbler_mite;

import com.norako.fracturia.registry.FracturiaEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** L'explosion d'un Humbler Mite. Elle épargne les blocs et les objets au sol, et laisse un nuage de spores. */
final class MiteBlast extends ExplosionDamageCalculator {
	/** Une explosion touche jusqu'à deux fois sa puissance : ici, 3 blocs. */
	private static final float POWER = 1.5F;
	private static final float RANGE = POWER * 2.0F;
	/** Dégâts tout près, jusqu'à cette distance, puis au bord. */
	private static final float DAMAGE = 8.0F;
	private static final float FULL_DAMAGE_RANGE = 1.5F;
	private static final float EDGE_DAMAGE = 2.0F;

	private MiteBlast() {
	}

	static void explode(ServerLevel level, HumblerMite mite) {
		Vec3 center = mite.position().add(0.0, mite.getBbHeight() / 2.0, 0.0);
		level.explode(mite, level.damageSources().explosion(mite, mite), new MiteBlast(), center.x, center.y, center.z, POWER, false,
			Level.ExplosionInteraction.NONE, ParticleTypes.POOF, ParticleTypes.POOF, WeightedList.of(), SoundEvents.GENERIC_EXPLODE);
		mite.playSound(SoundEvents.PUFFER_FISH_BLOW_OUT, 1.5F, 0.6F);
		SporeCloud cloud = new SporeCloud(FracturiaEntities.SPORE_CLOUD, level);
		cloud.setPos(mite.position());
		level.addFreshEntity(cloud);
	}

	/** @param exposure part du corps que rien n'abrite, de 0 à 1 */
	@Override
	public float getEntityDamageAmount(Explosion explosion, Entity entity, float exposure) {
		// Sinon, en mourant, elle détruirait son propre butin.
		if (entity instanceof ItemEntity) {
			return 0.0F;
		}
		float distance = (float) Math.sqrt(entity.getBoundingBox().distanceToSqr(explosion.center()));
		float away = Mth.clamp((distance - FULL_DAMAGE_RANGE) / (RANGE - FULL_DAMAGE_RANGE), 0.0F, 1.0F);
		return exposure * Mth.lerp(away, DAMAGE, EDGE_DAMAGE);
	}
}
