package com.norako.fracturia.corruption;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.norako.fracturia.Fracturia;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;

/**
 * Variante corrompue d'une créature, lue dans {@code data/<namespace>/fracturia/corruption/<nom>.json}.
 * Une créature sans fichier ne peut pas être corrompue.
 *
 * @param entity la créature concernée
 * @param stats  ses multiplicateurs de statistiques
 */
public record CorruptionVariant(EntityType<?> entity, CorruptionStats stats) {
	public static final ResourceKey<Registry<CorruptionVariant>> REGISTRY =
		ResourceKey.createRegistryKey(Fracturia.id("corruption"));

	public static final Codec<CorruptionVariant> CODEC = RecordCodecBuilder.create(instance -> instance.group(
		BuiltInRegistries.ENTITY_TYPE.byNameCodec().fieldOf("entity").forGetter(CorruptionVariant::entity),
		CorruptionStats.CODEC.optionalFieldOf("stats", CorruptionStats.DOUBLED).forGetter(CorruptionVariant::stats)
	).apply(instance, CorruptionVariant::new));
}
