package com.norako.fracturia.registry;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.dimension.sift.structure.BurrowPiece;
import com.norako.fracturia.dimension.sift.structure.BurrowStructure;
import com.norako.fracturia.dimension.sift.structure.NestPiece;
import com.norako.fracturia.dimension.sift.structure.NestStructure;
import com.norako.fracturia.dimension.sift.structure.OutsideBurrowFilter;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

/**
 * Registre des structures de Fracturia, rangées par dimension.
 * Leurs réglages sont dans data/fracturia/worldgen/structure et structure_set.
 */
public final class FracturiaStructures {
	// ===== THE SIFT =====
	/** Le terrier de l'Humbler Imago. */
	public static final StructureType<BurrowStructure> HUMBLER_BURROW =
		Registry.register(BuiltInRegistries.STRUCTURE_TYPE, Fracturia.id("humbler_burrow"), () -> BurrowStructure.CODEC);
	public static final StructurePieceType HUMBLER_BURROW_PIECE =
		Registry.register(BuiltInRegistries.STRUCTURE_PIECE, Fracturia.id("humbler_burrow"), (StructurePieceType.ContextlessType) BurrowPiece::new);

	/** Le Sculker nest, l'arène du Monarch : à ciel ouvert ou dans une grande salle sous terre. */
	public static final StructureType<NestStructure> SCULKER_NEST =
		Registry.register(BuiltInRegistries.STRUCTURE_TYPE, Fracturia.id("sculker_nest"), () -> NestStructure.CODEC);
	public static final StructurePieceType SCULKER_NEST_PIECE =
		Registry.register(BuiltInRegistries.STRUCTURE_PIECE, Fracturia.id("sculker_nest"), (StructurePieceType.ContextlessType) NestPiece::new);

	private FracturiaStructures() {
	}

	public static void register() {
		Registry.register(BuiltInRegistries.PLACEMENT_MODIFIER_TYPE, Fracturia.id("outside_burrow"), OutsideBurrowFilter.CODEC);
	}
}
