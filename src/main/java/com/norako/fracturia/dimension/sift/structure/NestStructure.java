package com.norako.fracturia.dimension.sift.structure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.norako.fracturia.registry.FracturiaStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.StructureType;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.Optional;

/** Choisit où bâtir un Sculker nest : sur un terrain assez plat, ou dans la roche, loin sous la surface. */
public final class NestStructure extends Structure {
	public static final MapCodec<NestStructure> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
		settingsCodec(instance),
		Codec.BOOL.fieldOf("cave").forGetter(structure -> structure.cave)
	).apply(instance, NestStructure::new));

	private static final int SAMPLES = 8;
	private static final double SAMPLE_RADIUS = 40.0;
	/** Écart le plus grand entre le point le plus haut et le plus bas du terrain. */
	private static final int MAX_SLOPE = 20;
	/** Le sol de l'arène est à cette profondeur sous le terrain. */
	private static final int DEPTH = 3;
	private static final int LOWEST_SURFACE = 40;

	/** Roche à garder au-dessus de la voûte et sous le sol. */
	private static final int ROOF = 6;
	private static final int BEDROCK_MARGIN = 14;
	private static final int CAVE_ATTEMPTS = 12;

	private final boolean cave;

	public NestStructure(StructureSettings settings, boolean cave) {
		super(settings);
		this.cave = cave;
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
			if (!cave && !context.couldValidBiomeExistInTerrainColumn(sampleX, sampleZ)) {
				return Optional.empty();
			}
			heights[i] = height(context, sampleX, sampleZ);
		}
		Arrays.sort(heights);
		return cave ? underground(context, x, z, heights[0]) : onSurface(context, x, z, heights);
	}

	private Optional<GenerationStub> onSurface(GenerationContext context, int x, int z, int[] heights) {
		if (heights[0] < LOWEST_SURFACE || heights[SAMPLES] - heights[0] > MAX_SLOPE) {
			return Optional.empty();
		}
		return Optional.of(stub(context, new BlockPos(x, heights[SAMPLES / 2], z), DEPTH));
	}

	private Optional<GenerationStub> underground(GenerationContext context, int x, int z, int surface) {
		int lowest = context.heightAccessor().getMinY() + BEDROCK_MARGIN;
		int highest = surface - NestShape.DOME_HEIGHT - ROOF;
		for (int attempt = 0; attempt < CAVE_ATTEMPTS && highest > lowest; attempt++) {
			GenerationStub stub = stub(context, new BlockPos(x, context.random().nextIntBetweenInclusive(lowest, highest), z), 0);
			if (context.isValidBiome(stub)) {
				return Optional.of(stub);
			}
		}
		return Optional.empty();
	}

	private GenerationStub stub(GenerationContext context, BlockPos at, int depth) {
		Direction front = Direction.Plane.HORIZONTAL.getRandomDirection(context.random());
		long seed = context.random().nextLong();
		return new GenerationStub(at, builder -> builder.addPiece(new NestPiece(at.below(depth), front, seed, cave)));
	}

	/** Le milieu du nid qui se trouve à cet endroit, ou rien. */
	public static @Nullable BlockPos find(StructureManager structures, BlockPos pos) {
		for (StructureStart start : structures.startsForStructure(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()), NestStructure.class::isInstance)) {
			for (StructurePiece piece : start.getPieces()) {
				if (piece instanceof NestPiece nest && nest.getBoundingBox().isInside(pos)) {
					return nest.center();
				}
			}
		}
		return null;
	}

	private static int height(GenerationContext context, int x, int z) {
		return context.chunkGenerator().getFirstFreeHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState());
	}

	@Override
	public StructureType<?> type() {
		return FracturiaStructures.SCULKER_NEST;
	}
}
