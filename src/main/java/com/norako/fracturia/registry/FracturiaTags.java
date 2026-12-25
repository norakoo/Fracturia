package com.norako.fracturia.registry;

import com.norako.fracturia.Fracturia;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;

/**
 * Étiquettes de blocs, de biomes et de créatures de Fracturia, rangées par dimension.
 */
public final class FracturiaTags {
	// ===== THE SIFT =====

	/** Les sols naturels du Sift : les plantes y poussent et les corrompus y apparaissent. */
	public static final TagKey<Block> SIFT_GROUND = block("sift_ground");
	/** Les roches et les sols que le Sculk recouvre dans les profondeurs du Sift. */
	public static final TagKey<Block> SCULK_SPREADS_ON = block("sculk_spreads_on");
	/** Les biomes où les Seedlings sont les plus nombreux. */
	public static final TagKey<Biome> SEEDLING_HOMES = biome("seedling_homes");
	/** Toute la famille des Sifters : le Sprout les aide, et sa mort les enrage. */
	public static final TagKey<EntityType<?>> SIFTERS = entity("sifters");

	private FracturiaTags() {
	}

	private static TagKey<Block> block(String name) {
		return TagKey.create(Registries.BLOCK, Fracturia.id(name));
	}

	private static TagKey<Biome> biome(String name) {
		return TagKey.create(Registries.BIOME, Fracturia.id(name));
	}

	private static TagKey<EntityType<?>> entity(String name) {
		return TagKey.create(Registries.ENTITY_TYPE, Fracturia.id(name));
	}
}
