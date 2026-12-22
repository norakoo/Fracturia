package com.norako.fracturia.corruption.ability;

import java.util.Optional;
import java.util.function.Function;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.SimpleExplosionDamageCalculator;

/** Bourrasque du breeze corrompu : celle de Minecraft, avec un recul multiplié. */
public final class StrongGust extends SimpleExplosionDamageCalculator {
	private final float strength;

	public StrongGust(float strength) {
		super(true, false, Optional.empty(), BuiltInRegistries.BLOCK.get(BlockTags.BLOCKS_WIND_CHARGE_EXPLOSIONS).map(Function.identity()));
		this.strength = strength;
	}

	@Override
	public float getKnockbackMultiplier(Entity entity) {
		return super.getKnockbackMultiplier(entity) * strength;
	}
}
