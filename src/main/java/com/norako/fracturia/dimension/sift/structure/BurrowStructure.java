package com.norako.fracturia.dimension.sift.structure;

import com.mojang.serialization.MapCodec;
import com.norako.fracturia.registry.FracturiaStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Arrays;
import java.util.Optional;

/** Choisit où creuser le terrier de l'Humbler Imago : un endroit assez plat, entouré de désert. */
public final class BurrowStructure extends Structure {
	public static final MapCodec<BurrowStructure> CODEC = simpleCodec(BurrowStructure::new);

	private static final int SAMPLES = 8;
	private static final double SAMPLE_RADIUS = 38.0;
	/** Écart le plus grand entre le point le plus haut et le plus bas du terrain. */
	private static final int MAX_SLOPE = 22;
	/** Le sol de l'arène est à cette profondeur sous le désert. */
	private static final int DEPTH = 9;
	private static final int LOWEST = 40;

	public BurrowStructure(StructureSettings settings) {
		super(settings);
	}

	@Override
	protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
		int x = context.chunkPos().getMiddleBlockX();
		int z = context.chunkPos().getMiddleBlockZ();
		int[] heights = new int[SAMPLES + 1];
		heights[SAMPLES] = height(context, x, z);
		for (int i = 0; i < SAMPLES; i++) {
			int sampleX = x + Mth.floor(Mth.cos(Mth.TWO_PI * i / SAMPLES) * SAMPLE_RADIUS);
			int sampleZ = z + Mth.floor(Mth.sin(Mth.TWO_PI * i / SAMPLES) * SAMPLE_RADIUS);
			if (!context.couldValidBiomeExistInTerrainColumn(sampleX, sampleZ)) {
				return Optional.empty();
			}
			heights[i] = height(context, sampleX, sampleZ);
		}
		Arrays.sort(heights);
		if (heights[0] < LOWEST || heights[SAMPLES] - heights[0] > MAX_SLOPE) {
			return Optional.empty();
		}
		BlockPos surface = new BlockPos(x, heights[SAMPLES / 2], z);
		Direction front = Direction.Plane.HORIZONTAL.getRandomDirection(context.random());
		long seed = context.random().nextLong();
		return Optional.of(new GenerationStub(surface, builder -> builder.addPiece(new BurrowPiece(surface.below(DEPTH), front, seed))));
	}

	/** Vrai si cet endroit est dans un terrier ou juste autour. */
	public static boolean contains(StructureManager structures, BlockPos pos) {
		for (StructureStart start : structures.startsForStructure(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()), BurrowStructure.class::isInstance)) {
			if (start.getBoundingBox().isInside(pos)) {
				return true;
			}
		}
		return false;
	}

	private static int height(GenerationContext context, int x, int z) {
		return context.chunkGenerator().getFirstFreeHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState());
	}

	@Override
	public StructureType<?> type() {
		return FracturiaStructures.HUMBLER_BURROW;
	}
}
