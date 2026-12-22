package com.norako.fracturia.advancement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.advancements.triggers.SimpleCriterionTrigger;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/** Condition d'avancement : le joueur tue une créature corrompue, n'importe laquelle ou d'un type précis. */
public final class CorruptedMobKilledTrigger extends SimpleCriterionTrigger<CorruptedMobKilledTrigger.Instance> {
	@Override
	public Codec<Instance> codec() {
		return Instance.CODEC;
	}

	public void trigger(ServerPlayer player, EntityType<?> killed) {
		this.trigger(player, instance -> instance.mob().isEmpty() || instance.mob().get() == killed);
	}

	/**
	 * @param player conditions sur le joueur
	 * @param mob    type de créature à tuer ; absent, toutes comptent
	 */
	public record Instance(Optional<Holder<LootItemCondition>> player, Optional<EntityType<?>> mob)
			implements SimpleCriterionTrigger.SimpleInstance {
		public static final Codec<Instance> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			LootItemCondition.CODEC.optionalFieldOf("player").forGetter(Instance::player),
			BuiltInRegistries.ENTITY_TYPE.byNameCodec().optionalFieldOf("mob").forGetter(Instance::mob)
		).apply(instance, Instance::new));
	}
}
