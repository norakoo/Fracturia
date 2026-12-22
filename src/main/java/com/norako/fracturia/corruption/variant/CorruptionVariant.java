package com.norako.fracturia.corruption.variant;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.corruption.revival.RevivalRules;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;

/**
 * Variante corrompue d'une créature, lue dans {@code data/<namespace>/fracturia/corruption/<nom>.json}.
 * Une créature sans fichier ne peut pas être corrompue.
 *
 * @param entity    la créature concernée
 * @param stats     ses multiplicateurs de statistiques
 * @param abilities ses capacités
 * @param revival   ses chances de revivre corrompue en mourant près du Sculk
 * @param texture   son apparence : {@code fracturia:zombie} utilise {@code textures/entity/corrupted/zombie.png}
 *                  et {@code zombie_glow.png} (partie lumineuse), plus {@code zombie_baby.png} et
 *                  {@code zombie_baby_glow.png} pour les bébés. Absente : apparence normale.
 */
public record CorruptionVariant(EntityType<?> entity, CorruptionStats stats, List<CorruptionAbility> abilities,
		RevivalRules revival, Optional<Identifier> texture) {
	public static final ResourceKey<Registry<CorruptionVariant>> REGISTRY =
		ResourceKey.createRegistryKey(Fracturia.id("corruption"));

	public static final Codec<CorruptionVariant> CODEC = RecordCodecBuilder.create(instance -> instance.group(
		BuiltInRegistries.ENTITY_TYPE.byNameCodec().fieldOf("entity").forGetter(CorruptionVariant::entity),
		CorruptionStats.CODEC.optionalFieldOf("stats", CorruptionStats.DEFAULT).forGetter(CorruptionVariant::stats),
		CorruptionAbility.CODEC.listOf().optionalFieldOf("abilities", List.of()).forGetter(CorruptionVariant::abilities),
		RevivalRules.CODEC.optionalFieldOf("revival", RevivalRules.DEFAULT).forGetter(CorruptionVariant::revival),
		Identifier.CODEC.optionalFieldOf("texture").forGetter(CorruptionVariant::texture)
	).apply(instance, CorruptionVariant::new));

	public boolean has(CorruptionAbility ability) {
		return abilities.contains(ability);
	}
}
