package com.norako.fracturia.dimension.sift.structure;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/**
 * Empêche un décor de pousser sur le terrier de l'Humbler Imago. À ajouter à son placement, dans
 * data/fracturia/worldgen/placed_feature, avec le type fracturia:outside_burrow.
 */
public final class OutsideBurrowFilter implements PlacementFilter {
	private static final OutsideBurrowFilter INSTANCE = new OutsideBurrowFilter();
	public static final MapCodec<OutsideBurrowFilter> CODEC = MapCodec.unit(INSTANCE);

	private OutsideBurrowFilter() {
	}

	@Override
	public boolean shouldPlace(PlacementContext context, RandomSource random, BlockPos origin) {
		WorldGenLevel level = context.getLevel();
		StructureManager structures = level.getLevel().structureManager();
		if (level instanceof WorldGenRegion region) {
			structures = structures.forWorldGenRegion(region);
		}
		for (StructureStart start : structures.startsForStructure(SectionPos.blockToSectionCoord(origin.getX()), SectionPos.blockToSectionCoord(origin.getZ()), BurrowStructure.class::isInstance)) {
			if (start.getBoundingBox().isInside(origin)) {
				return false;
			}
		}
		return true;
	}

	@Override
	public MapCodec<OutsideBurrowFilter> codec() {
		return CODEC;
	}
}
