package com.norako.fracturia.dimension.sift.entity.humbler_grub;

import com.norako.fracturia.dimension.sift.entity.SiftCreature;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;

/** L'explosion d'une flaque d'acide. Elle épargne les blocs, les objets au sol et les créatures du Sift. */
final class AcidBlast extends ExplosionDamageCalculator {
	/** Une explosion touche jusqu'à deux fois sa puissance : ici, 2,5 blocs. */
	static final float POWER = 1.25F;
	private static final float RANGE = POWER * 2.0F;
	/** Dégâts dans la flaque, puis au bord de l'explosion. */
	private static final float DAMAGE = 6.0F;
	private static final float EDGE_DAMAGE = 2.0F;

	@Override
	public boolean shouldDamageEntity(Explosion explosion, Entity entity) {
		return entity instanceof LivingEntity && !(entity instanceof SiftCreature);
	}

	/** Les créatures du Sift ne sont pas projetées non plus. */
	@Override
	public float getKnockbackMultiplier(Entity entity) {
		return entity instanceof SiftCreature ? 0.0F : super.getKnockbackMultiplier(entity);
	}

	/** @param exposure part du corps que rien n'abrite, de 0 à 1 */
	@Override
	public float getEntityDamageAmount(Explosion explosion, Entity entity, float exposure) {
		float distance = (float) Math.sqrt(entity.getBoundingBox().distanceToSqr(explosion.center()));
		float away = Mth.clamp((distance - AcidPuddle.RADIUS) / (RANGE - AcidPuddle.RADIUS), 0.0F, 1.0F);
		return exposure * Mth.lerp(away, DAMAGE, EDGE_DAMAGE);
	}
}
