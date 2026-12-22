package com.norako.fracturia.corruption;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.corruption.revival.CorruptionRevival;
import com.norako.fracturia.corruption.variant.CorruptionAbility;
import com.norako.fracturia.corruption.variant.CorruptionState;
import com.norako.fracturia.corruption.variant.CorruptionVariant;
import com.norako.fracturia.registry.FracturiaAttachments;
import java.util.Optional;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.registry.DynamicRegistries;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/**
 * Corruption des créatures : un état définitif posé sur une créature existante,
 * qui garde son équipement, son nom et son comportement.
 */
public final class Corruption {
	private static final Identifier MODIFIER = Fracturia.id("corruption");

	/** Durée de l'Obscurité infligée par un coup (5 secondes). */
	public static final int DARKNESS_TICKS = 100;

	private Corruption() {
	}

	public static void register() {
		DynamicRegistries.registerSynced(CorruptionVariant.REGISTRY, CorruptionVariant.CODEC);
		CorruptionRevival.register();

		// Au chargement, les stats sont remises à jour : une modification du JSON touche aussi les mobs déjà corrompus.
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof Mob mob && isCorrupted(mob)) {
				applyStats(mob);
			}
		});
		// La corruption est irréversible : elle suit la créature qui se transforme (zombie → noyé).
		ServerLivingEntityEvents.MOB_CONVERSION.register((previous, converted, params) -> {
			if (isCorrupted(previous)) {
				corrupt(converted);
			}
		});
		ServerLivingEntityEvents.AFTER_DAMAGE.register((victim, source, baseDamage, damageTaken, blocked) -> {
			if (!blocked && source.getEntity() instanceof Mob attacker && hasAbility(attacker, CorruptionAbility.DARKNESS)) {
				darken(victim, attacker);
			}
		});
	}

	/** Plonge la victime dans l'Obscurité. */
	public static void darken(LivingEntity victim, Mob source) {
		victim.addEffect(new MobEffectInstance(MobEffects.DARKNESS, DARKNESS_TICKS), source);
	}

	/** Disponible côté serveur et côté client. */
	public static boolean isCorrupted(Entity entity) {
		return entity.hasAttached(FracturiaAttachments.CORRUPTION);
	}

	/** La variante corrompue prévue pour cette créature, si elle en a une. */
	public static Optional<CorruptionVariant> variantOf(Level level, EntityType<?> type) {
		return level.registryAccess().lookupOrThrow(CorruptionVariant.REGISTRY).stream()
			.filter(variant -> variant.entity() == type)
			.findFirst();
	}

	/** {@code true} si la créature est corrompue et que sa variante possède cette capacité. */
	public static boolean hasAbility(Mob mob, CorruptionAbility ability) {
		return isCorrupted(mob) && variantOf(mob.level(), mob.getType()).filter(variant -> variant.has(ability)).isPresent();
	}

	/**
	 * Corrompt la créature et lui rend toute sa vie, feu éteint (côté serveur).
	 *
	 * @return {@code false} si elle est déjà corrompue ou n'a pas de variante corrompue
	 */
	public static boolean corrupt(Mob mob) {
		if (isCorrupted(mob) || variantOf(mob.level(), mob.getType()).isEmpty()) {
			return false;
		}
		mob.setAttached(FracturiaAttachments.CORRUPTION, CorruptionState.CORRUPTED);
		applyStats(mob);
		mob.setHealth(mob.getMaxHealth());
		mob.clearFire();
		return true;
	}

	/**
	 * Multiplicateur des dégâts à distance d'une créature corrompue (flèches, magie, rayon, onde sonore...).
	 * Ses coups directs passent déjà par son attribut de dégâts.
	 */
	public static float rangedDamageMultiplier(DamageSource source) {
		return source.getEntity() instanceof Mob attacker && !isMeleeHit(source, attacker) ? damageMultiplier(attacker) : 1.0f;
	}

	private static boolean isMeleeHit(DamageSource source, Mob attacker) {
		return source.getDirectEntity() == attacker && !source.is(DamageTypes.INDIRECT_MAGIC)
			&& !source.is(DamageTypes.THORNS) && !source.is(DamageTypes.SONIC_BOOM);
	}

	/** Multiplicateur de dégâts de la créature, 1 si elle n'est pas corrompue. */
	public static float damageMultiplier(Mob mob) {
		if (!isCorrupted(mob)) {
			return 1.0f;
		}
		return variantOf(mob.level(), mob.getType()).map(variant -> (float) variant.stats().damage()).orElse(1.0f);
	}

	private static void applyStats(Mob mob) {
		variantOf(mob.level(), mob.getType()).map(CorruptionVariant::stats).ifPresent(stats -> {
			multiply(mob, Attributes.MAX_HEALTH, stats.health());
			multiply(mob, Attributes.ATTACK_DAMAGE, stats.damage());
			multiply(mob, Attributes.MOVEMENT_SPEED, stats.speedAttribute());
			multiply(mob, Attributes.ARMOR, stats.armor());
			// Si la vie maximale a baissé dans le JSON, la vie actuelle ne doit pas la dépasser.
			mob.setHealth(Math.min(mob.getHealth(), mob.getMaxHealth()));
		});
	}

	private static void multiply(Mob mob, Holder<Attribute> attribute, double multiplier) {
		AttributeInstance instance = mob.getAttribute(attribute);
		if (instance != null) {
			instance.addOrReplacePermanentModifier(
				new AttributeModifier(MODIFIER, multiplier - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		}
	}
}
