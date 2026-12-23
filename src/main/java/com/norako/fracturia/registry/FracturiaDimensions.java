package com.norako.fracturia.registry;

import com.norako.fracturia.Fracturia;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

/**
 * Dimensions de Fracturia et biomes dont le code a besoin. Leur contenu est décrit dans data/fracturia.
 */
public final class FracturiaDimensions {
	// ===== THE SIFT =====

	public static final ResourceKey<Level> THE_SIFT = ResourceKey.create(Registries.DIMENSION, Fracturia.id("the_sift"));
	/** Le biome où se dresse toujours le portail du Sift. */
	public static final ResourceKey<Biome> SINGERS_MEADOW = ResourceKey.create(Registries.BIOME, Fracturia.id("singers_meadow"));

	public static final ResourceKey<Biome> ICHOR_PONDS = ResourceKey.create(Registries.BIOME, Fracturia.id("ichor_ponds"));
	public static final ResourceKey<Biome> LULLABY_CAVE = ResourceKey.create(Registries.BIOME, Fracturia.id("lullaby_cave"));

	// ===== ARKONIA =====

	// ===== BIRUNIA =====

	// ===== ICEOLIA =====

	// ===== IRIDIA =====

	// ===== LUMINIA =====

	// ===== STELLARIA =====

	// ===== VELIA =====

	// ===== ZYPHIA =====

	// ===== XYLOGIA =====

	private FracturiaDimensions() {
	}
}
