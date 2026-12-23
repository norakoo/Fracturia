package com.norako.fracturia.registry;

import com.norako.fracturia.Fracturia;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * Registre des particules de Fracturia, rangées par dimension.
 */
public final class FracturiaParticles {
	// ===== THE SIFT =====

	/** Poussière lumineuse, cyan ou rose, qui flotte dans l'air du Sift. */
	public static final SimpleParticleType SIFT_MOTE = Registry.register(BuiltInRegistries.PARTICLE_TYPE, Fracturia.id("sift_mote"), FabricParticleTypes.simple());

	private FracturiaParticles() {
	}

	/** Force le chargement de la classe, donc l'enregistrement des particules. */
	public static void register() {
	}
}
