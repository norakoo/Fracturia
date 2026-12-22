package com.norako.fracturia.registry;

import com.norako.fracturia.Fracturia;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * Dimensions de Fracturia. Leur contenu est décrit dans data/fracturia/dimension.
 */
public final class FracturiaDimensions {
	// ===== THE SIFT =====

	public static final ResourceKey<Level> THE_SIFT = ResourceKey.create(Registries.DIMENSION, Fracturia.id("the_sift"));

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
