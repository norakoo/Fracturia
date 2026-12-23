package com.norako.fracturia.registry;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.dimension.sift.ichor.IchorFluid;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.material.FlowingFluid;

/**
 * Registre des liquides de Fracturia. Leurs blocs sont dans {@link FracturiaBlocks}, leurs seaux dans {@link FracturiaItems}.
 */
public final class FracturiaFluids {
	// ===== THE SIFT =====

	public static final FlowingFluid FLOWING_ICHOR = register("flowing_ichor", new IchorFluid.Flowing());
	public static final FlowingFluid ICHOR = register("ichor", new IchorFluid.Source());

	private FracturiaFluids() {
	}

	private static FlowingFluid register(String name, FlowingFluid fluid) {
		return Registry.register(BuiltInRegistries.FLUID, Fracturia.id(name), fluid);
	}

	/** Force le chargement de la classe, donc l'enregistrement des liquides. */
	public static void register() {
	}
}
