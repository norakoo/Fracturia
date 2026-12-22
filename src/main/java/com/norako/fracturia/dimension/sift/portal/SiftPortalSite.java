package com.norako.fracturia.dimension.sift.portal;

import com.norako.fracturia.registry.FracturiaBlocks;
import java.util.Arrays;
import java.util.OptionalInt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Trouve la place du portail dans le relief du Sift, puis lui aménage une esplanade de roche.
 */
final class SiftPortalSite {
	/** Le portail ne descend jamais au fond d'un gouffre : l'esplanade avance alors dans le vide. */
	private static final int LOWEST_FLOOR = 58;
	/** Taille de l'esplanade de chaque côté de la membrane, et au bout du cadre. */
	private static final int DEPTH = 9;
	private static final int SIDE = 6;
	private static final int HEADROOM = 3;
	/** Part du bord de l'esplanade qui est couverte de mousse. */
	private static final float MOSSY_EDGE = 0.35F;
	/** Pont naturel qui relie l'esplanade à la terre ferme quand elle est au-dessus du vide. */
	private static final int BRIDGE_REACH = 80;
	private static final int BRIDGE_DIRECTIONS = 24;
	private static final int BRIDGE_HALF_WIDTH = 2;
	/** Écart de hauteur accepté entre le pont et le sol où il arrive. */
	private static final int BRIDGE_STEP = 3;

	private SiftPortalSite() {
	}

	/** Hauteur du bas de la membrane si le portail existe déjà. */
	static OptionalInt findPortal(ServerLevel sift, BlockPos corner) {
		BlockPos.MutableBlockPos pos = corner.mutable();
		for (int y = sift.getMinY(); y <= sift.getMaxY(); y++) {
			if (sift.getBlockState(pos.setY(y)).is(FracturiaBlocks.SIFT_MEMBRANE)) {
				return OptionalInt.of(y);
			}
		}
		return OptionalInt.empty();
	}

	/** Hauteur médiane du terrain autour du futur portail. */
	static int chooseFloor(ServerLevel sift, BlockPos corner, int width, Direction.Axis axis) {
		Direction.Axis across = axis == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
		int[] heights = new int[9];
		for (int n = 0; n < heights.length; n++) {
			BlockPos pos = corner.relative(axis, (n % 3) * (width - 1) / 2).relative(across, (n / 3 - 1) * DEPTH);
			heights[n] = terrainHeight(sift, pos.getX(), pos.getZ());
		}
		Arrays.sort(heights);
		return Math.max(heights[heights.length / 2], LOWEST_FLOOR);
	}

	/** Première couche d'air du terrain naturel, sans créer le chunk. */
	private static int terrainHeight(ServerLevel sift, int x, int z) {
		return sift.getChunkSource().getGenerator()
			.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, sift, sift.getChunkSource().randomState());
	}

	/** Dégage l'espace autour du portail et pose un sol de roche, plus épais au centre qu'au bord. */
	static void prepare(ServerLevel sift, BlockPos corner, BlockPos end, Direction.Axis axis) {
		Direction.Axis across = axis == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
		int width = end.get(axis) - corner.get(axis) + 1;
		float halfWidth = width / 2.0F + SIDE;
		for (int along = -SIDE; along < width + SIDE; along++) {
			for (int depth = -DEPTH; depth <= DEPTH; depth++) {
				float edge = 1.0F - Mth.square((along + 0.5F - width / 2.0F) / halfWidth) - Mth.square(depth / (DEPTH + 0.5F))
					+ (sift.getRandom().nextFloat() - 0.5F) * 0.12F;
				if (edge <= 0.0F) {
					continue;
				}
				BlockPos floor = corner.relative(axis, along).relative(across, depth).below();
				for (int y = end.getY() + HEADROOM; y > floor.getY(); y--) {
					sift.setBlock(floor.atY(y), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
				}
				sift.setBlock(floor, (edge < MOSSY_EDGE ? FracturiaBlocks.DREAMMOSS : FracturiaBlocks.ECHORITE).defaultBlockState(), Block.UPDATE_CLIENTS);
				int thickness = 2 + Math.round(edge * DEPTH);
				for (int n = 1; n <= thickness; n++) {
					BlockPos below = floor.below(n);
					if (!sift.getBlockState(below).isSolidRender() || sift.getBlockState(below).is(FracturiaBlocks.DREAMMOSS)) {
						sift.setBlock(below, FracturiaBlocks.ECHORITE.defaultBlockState(), Block.UPDATE_CLIENTS);
					}
				}
			}
		}
	}

	/** Trace un pont de roche vers le sol le plus proche à la même hauteur. Rien à faire si l'esplanade touche déjà la terre. */
	static void connect(ServerLevel sift, BlockPos corner, BlockPos end) {
		int floor = corner.getY();
		int centerX = (corner.getX() + end.getX()) / 2;
		int centerZ = (corner.getZ() + end.getZ()) / 2;
		int start = (Math.max(end.getX() - corner.getX(), end.getZ() - corner.getZ()) + 1) / 2 + SIDE + 1;
		for (int distance = start; distance <= BRIDGE_REACH; distance += 2) {
			for (int n = 0; n < BRIDGE_DIRECTIONS; n++) {
				float angle = n * Mth.TWO_PI / BRIDGE_DIRECTIONS;
				int height = terrainHeight(sift, centerX + Math.round(Mth.cos(angle) * distance), centerZ + Math.round(Mth.sin(angle) * distance));
				if (Math.abs(height - floor) <= BRIDGE_STEP) {
					if (distance > start) {
						buildBridge(sift, centerX, centerZ, angle, distance, floor, height);
					}
					return;
				}
			}
		}
	}

	private static void buildBridge(ServerLevel sift, int centerX, int centerZ, float angle, int length, int floor, int landing) {
		float cos = Mth.cos(angle);
		float sin = Mth.sin(angle);
		int reach = length + BRIDGE_HALF_WIDTH;
		for (int dx = -reach; dx <= reach; dx++) {
			for (int dz = -reach; dz <= reach; dz++) {
				float along = dx * cos + dz * sin;
				float across = Math.abs(dz * cos - dx * sin);
				if (along < DEPTH || along > length || across > BRIDGE_HALF_WIDTH + 0.5F) {
					continue;
				}
				int top = Math.round(Mth.lerp(Mth.clamp((along - DEPTH) / (length - DEPTH), 0.0F, 1.0F), floor, landing)) - 1;
				BlockPos surface = new BlockPos(centerX + dx, top, centerZ + dz);
				if (isPortal(sift, surface.above())) {
					continue;
				}
				for (int y = 1; y <= HEADROOM + 1; y++) {
					if (!isPortal(sift, surface.above(y))) {
						sift.setBlock(surface.above(y), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
					}
				}
				boolean mossy = across > BRIDGE_HALF_WIDTH - 0.5F;
				sift.setBlock(surface, (mossy ? FracturiaBlocks.DREAMMOSS : FracturiaBlocks.ECHORITE).defaultBlockState(), Block.UPDATE_CLIENTS);
				for (int n = 1; n <= (mossy ? 1 : 3); n++) {
					sift.setBlock(surface.below(n), FracturiaBlocks.ECHORITE.defaultBlockState(), Block.UPDATE_CLIENTS);
				}
			}
		}
	}

	private static boolean isPortal(ServerLevel sift, BlockPos pos) {
		return sift.getBlockState(pos).is(FracturiaBlocks.SIFT_MEMBRANE) || sift.getBlockState(pos).is(Blocks.REINFORCED_DEEPSLATE);
	}
}
