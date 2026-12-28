package com.norako.fracturia.dimension.sift.structure;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;

/**
 * Empêche un décor de pousser sur le terrier de l'Humbler Imago ou dans un Sculker nest. À ajouter à son placement, dans
 * data/fracturia/worldgen/placed_feature, avec le type fracturia:outside_burrow.
 */
public final class OutsideBurrowFilter implements PlacementFilter {
	private static final OutsideBurrowFilter INSTANCE = new OutsideBurrowFilter();
	public static final MapCodec<OutsideBurrowFilter> CODEC = MapCodec.unit(INSTANCE);

	private OutsideBurrowFilter() {
	}

	@Override
	public boolean shouldPlace(PlacementContext context, RandomSource random, BlockPos origin) {
		return isOutside(context.getLevel(), origin);
	}

	/** Faux dans un terrier ou dans un nid. À vérifier aussi par les décors qui débordent sur le chunk voisin. */
	public static boolean isOutside(WorldGenLevel level, BlockPos pos) {
		StructureManager structures = level.getLevel().structureManager();
		if (level instanceof WorldGenRegion region) {
			structures = structures.forWorldGenRegion(region);
		}
		return !BurrowStructure.contains(structures, pos) && NestStructure.find(structures, pos) == null;
	}

	@Override
	public MapCodec<OutsideBurrowFilter> codec() {
		return CODEC;
	}
}
