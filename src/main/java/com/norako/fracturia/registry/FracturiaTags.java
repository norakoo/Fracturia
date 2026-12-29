package com.norako.fracturia.registry;

import com.norako.fracturia.Fracturia;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;

/**
 * Étiquettes de blocs et de biomes de Fracturia, rangées par dimension.
 */
public final class FracturiaTags {
	// ===== THE SIFT =====

	/** Les sols naturels du Sift : les plantes y poussent et les corrompus y apparaissent. */
	public static final TagKey<Block> SIFT_GROUND = block("sift_ground");
	/** Le minerai de Siftite dans ses quatre roches : la Résonite vibre à côté. */
	public static final TagKey<Block> SIFTITE_ORES = block("siftite_ores");
	/** Les roches et les sols que le Sculk recouvre dans les profondeurs du Sift. */
	public static final TagKey<Block> SCULK_SPREADS_ON = block("sculk_spreads_on");
	/** Les biomes où les Seedlings sont les plus nombreux. */
	public static final TagKey<Biome> SEEDLING_HOMES = biome("seedling_homes");
	/** Les quatre biomes chauds : les Sculkers y sont très rares. */
	public static final TagKey<Biome> WARM_SIFT = biome("warm_sift");
	/** Les biomes des autres familles et des Echo Golems : aucun Sifter n'y apparaît. */
	public static final TagKey<Biome> WITHOUT_SIFTERS = biome("without_sifters");

	private FracturiaTags() {
	}

	private static TagKey<Block> block(String name) {
		return TagKey.create(Registries.BLOCK, Fracturia.id(name));
	}

	private static TagKey<Biome> biome(String name) {
		return TagKey.create(Registries.BIOME, Fracturia.id(name));
	}
}
