package com.norako.fracturia.dimension.sift.structure;

import com.norako.fracturia.dimension.sift.block.HumblerShrineBlock;
import com.norako.fracturia.registry.FracturiaBlocks;
import com.norako.fracturia.registry.FracturiaStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * Le terrier de l'Humbler Imago : une arène creusée dans le désert, son trou fermé par un voile, des côtes géantes et des cocons tout autour,
 * et l'autel qui le réveille, à l'entrée.
 */
public final class BurrowPiece extends StructurePiece {
	/** Un peu plus large que le terrier : les décors voisins savent ainsi qu'ils ne doivent pas y déborder. */
	private static final int MARGIN = 10;
	private static final int HEIGHT = 44;
	/** Sous l'arène, on comble les grottes sur cette épaisseur. */
	private static final int FOUNDATION = 8;

	private static final int RIBS = 20;
	private static final int RIB_STEPS = 80;
	private static final int COCOONS = 14;
	private static final double COCOON_CLEARANCE = 8.0;
	private static final int RIM_STONES = 46;

	private final BlockPos center;
	private final Direction front;
	private final BurrowShape shape;
	private final long seed;

	/**
	 * @param center le premier bloc d'air au-dessus du sol de l'arène, au milieu du trou
	 * @param front  le côté de l'entrée
	 */
	BurrowPiece(BlockPos center, Direction front, long seed) {
		super(FracturiaStructures.HUMBLER_BURROW_PIECE, 0, box(center));
		this.center = center;
		this.front = front;
		this.seed = seed;
		this.shape = new BurrowShape(seed);
	}

	public BurrowPiece(CompoundTag tag) {
		super(FracturiaStructures.HUMBLER_BURROW_PIECE, tag);
		center = new BlockPos(tag.getIntOr("x", 0), tag.getIntOr("y", 0), tag.getIntOr("z", 0));
		front = Direction.from2DDataValue(tag.getIntOr("front", 2));
		seed = tag.getLongOr("seed", 0L);
		shape = new BurrowShape(seed);
	}

	private static BoundingBox box(BlockPos center) {
		int reach = BurrowShape.REACH + MARGIN;
		return new BoundingBox(center.getX() - reach, center.getY() - BurrowShape.HOLE_DEPTH - 4, center.getZ() - reach,
			center.getX() + reach, center.getY() + HEIGHT, center.getZ() + reach);
	}

	@Override
	protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
		tag.putInt("x", center.getX());
		tag.putInt("y", center.getY());
		tag.putInt("z", center.getZ());
		tag.putInt("front", front.get2DDataValue());
		tag.putLong("seed", seed);
	}

	@Override
	public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator, RandomSource random, BoundingBox chunkBox, ChunkPos chunkPos, BlockPos reference) {
		Canvas canvas = new Canvas(level, chunkBox);
		for (int worldX = chunkBox.minX(); worldX <= chunkBox.maxX(); worldX++) {
			for (int worldZ = chunkBox.minZ(); worldZ <= chunkBox.maxZ(); worldZ++) {
				int dx = worldX - center.getX();
				int dz = worldZ - center.getZ();
				if (dx * dx + dz * dz <= BurrowShape.REACH * BurrowShape.REACH) {
					int terrain = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, worldX, worldZ) - center.getY();
					column(canvas, localX(dx, dz), localZ(dx, dz), terrain);
				}
			}
		}
		// Le même hasard dans chaque chunk : les décors à cheval sur deux chunks se raccordent
		RandomSource decor = RandomSource.create(seed);
		ribs(canvas, decor);
		rim(canvas, decor);
		cocoons(canvas, decor);
		altar(canvas);
		lights(canvas);
	}

	// ---- Repère local : l'entrée est toujours vers les z négatifs

	private int localX(int dx, int dz) {
		return switch (front) {
			case SOUTH -> -dx;
			case EAST -> dz;
			case WEST -> -dz;
			default -> dx;
		};
	}

	private int localZ(int dx, int dz) {
		return switch (front) {
			case SOUTH -> -dz;
			case EAST -> -dx;
			case WEST -> dx;
			default -> dz;
		};
	}

	/** Place des blocs dans le repère local, seulement dans la part du chunk en cours. */
	private final class Canvas {
		private final WorldGenLevel level;
		private final BoundingBox chunk;

		private Canvas(WorldGenLevel level, BoundingBox chunk) {
			this.level = level;
			this.chunk = chunk;
		}

		private BlockPos at(int x, int y, int z) {
			return switch (front) {
				case SOUTH -> center.offset(-x, y, -z);
				case EAST -> center.offset(-z, y, x);
				case WEST -> center.offset(z, y, -x);
				default -> center.offset(x, y, z);
			};
		}

		private void set(int x, int y, int z, BlockState state) {
			BlockPos pos = at(x, y, z);
			if (chunk.isInside(pos)) {
				level.setBlock(pos, state, Block.UPDATE_CLIENTS);
			}
		}

		private void set(double x, double y, double z, Block block) {
			set(Mth.floor(x + 0.5), Mth.floor(y), Mth.floor(z + 0.5), block.defaultBlockState());
		}

		private void clear(int x, int y, int z) {
			BlockPos pos = at(x, y, z);
			if (chunk.isInside(pos) && !level.getBlockState(pos).isAir()) {
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
		}

		/** Comble un vide sans toucher à la roche déjà en place. */
		private void support(int x, int y, int z, Block block) {
			BlockPos pos = at(x, y, z);
			if (chunk.isInside(pos) && (level.getBlockState(pos).isAir() || !level.getFluidState(pos).isEmpty())) {
				level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
		}
	}

	// ---- Terrain

	private void column(Canvas canvas, int x, int z, int terrain) {
		double away = Math.sqrt(x * x + z * z);
		double beyond = away - shape.arenaEdge(x, z);
		if (beyond < 0.0) {
			arenaColumn(canvas, x, z, away, terrain);
		} else {
			wallColumn(canvas, x, z, beyond, terrain);
		}
	}

	private void arenaColumn(Canvas canvas, int x, int z, double away, int terrain) {
		boolean hole = shape.isHole(x, z);
		if (away < BurrowShape.HOLE_RADIUS + 3.0) {
			for (int y = -BurrowShape.HOLE_DEPTH - 2; y < 0; y++) {
				if (hole && y == -1) {
					canvas.set(x, y, z, FracturiaBlocks.HUMBLER_VEIL.defaultBlockState());
				} else if (hole && y >= -BurrowShape.HOLE_DEPTH) {
					canvas.clear(x, y, z);
				} else {
					canvas.set(x, y, z, strata(x, y, z).defaultBlockState());
				}
			}
		} else {
			Block floor = shape.noise(x, z, 5.0, 4) + 0.35 * shape.value(x, z, 5) > 0.42 ? FracturiaBlocks.PALESILT : FracturiaBlocks.MUTED_GRAVEL;
			canvas.set(x, -1, z, floor.defaultBlockState());
			canvas.set(x, -2, z, FracturiaBlocks.MUTED_GRAVEL.defaultBlockState());
			for (int y = -FOUNDATION; y < -2; y++) {
				canvas.support(x, y, z, FracturiaBlocks.PALESILT);
			}
		}
		clearAbove(canvas, x, 0, z, terrain);
	}

	private void wallColumn(Canvas canvas, int x, int z, double beyond, int terrain) {
		if (shape.isEntrance(x, z)) {
			// Le chemin monte jusqu'au désert, ou y descend si le désert est plus bas que l'arène
			int climb = shape.entranceFloor(z);
			int floor = Mth.clamp(terrain, -climb, climb);
			canvas.set(x, floor - 1, z, FracturiaBlocks.MUTED_GRAVEL.defaultBlockState());
			for (int y = Math.min(terrain, floor - 5); y < floor - 1; y++) {
				canvas.support(x, y, z, FracturiaBlocks.PALESILT);
			}
			clearAbove(canvas, x, floor, z, terrain);
			return;
		}
		int ground = Mth.floor(shape.ground(x, z, beyond, terrain) + 0.5);
		if (ground == terrain && beyond > 16.0) {
			return;
		}
		for (int y = -FOUNDATION; y < ground; y++) {
			if (y >= ground - 2) {
				canvas.set(x, y, z, FracturiaBlocks.HUSKDUST.defaultBlockState());
			} else if (beyond < 9.0) {
				canvas.set(x, y, z, strata(x, y, z).defaultBlockState());
			} else {
				canvas.support(x, y, z, FracturiaBlocks.PALESILT);
			}
		}
		clearAbove(canvas, x, ground, z, terrain);
	}

	/** Vide la colonne jusqu'au-dessus du désert, avec les décors qui y étaient posés. */
	private static void clearAbove(Canvas canvas, int x, int from, int z, int terrain) {
		for (int y = from; y < Math.min(HEIGHT, Math.max(from, terrain) + 20); y++) {
			canvas.clear(x, y, z);
		}
	}

	/** Les couches de terre visibles dans les parois. */
	private Block strata(int x, int y, int z) {
		int level = y + Mth.floor(1.4 * shape.noise(x, z, 9.0, 6) + 0.5);
		if (level < -9) {
			return FracturiaBlocks.SOMNOLITH;
		}
		return Math.floorMod(level, 5) < 3 ? FracturiaBlocks.PALESILT : FracturiaBlocks.MUTED_GRAVEL;
	}

	// ---- Décors

	/** D'immenses côtes plantées dans la paroi, recourbées vers le centre. */
	private static void ribs(Canvas canvas, RandomSource random) {
		for (int i = 0; i < RIBS; i++) {
			double angle = Mth.TWO_PI * (i + 0.5) / RIBS + 0.05;
			double tall = 15.0 + 3.0 * random.nextDouble();
			double cos = Math.cos(angle);
			double sin = Math.sin(angle);
			// Aucune devant l'entrée
			if (sin < -0.97) {
				continue;
			}
			for (int step = 0; step <= RIB_STEPS; step++) {
				double way = step / (double) RIB_STEPS;
				double radius = BurrowShape.ARENA_RADIUS + 2.9 - 9.5 * Math.pow(way, 2.2);
				double height = 1.0 + tall * Math.pow(Math.sin(way * Mth.HALF_PI), 0.9);
				double width = 1.5 * (1.0 - way) + 0.4;
				for (int side = -1; side <= 1; side++) {
					for (int depth = -1; depth <= 1; depth++) {
						canvas.set(cos * radius + side * width * 0.75, height, sin * radius + depth * width * 0.75, FracturiaBlocks.HUMBLER_BONE);
					}
				}
			}
		}
	}

	/** La terre remuée et les dents d'os autour du trou. */
	private static void rim(Canvas canvas, RandomSource random) {
		for (int i = 0; i < RIM_STONES; i++) {
			double angle = Mth.TWO_PI * i / RIM_STONES;
			double radius = 6.6 + 0.9 * random.nextDouble();
			Block stone = random.nextFloat() < 0.6F ? FracturiaBlocks.PALESILT : FracturiaBlocks.MUTED_GRAVEL;
			int tall = 1 + random.nextInt(2);
			canvas.set(Math.cos(angle) * radius, 0.0, Math.sin(angle) * radius, stone);
			if (i % 5 == 0) {
				for (int y = 0; y <= tall; y++) {
					canvas.set(Math.cos(angle) * 7.6, y, Math.sin(angle) * 7.6, FracturiaBlocks.HUMBLER_BONE);
				}
			}
		}
	}

	/** Des cocons vides le long de la paroi. */
	private static void cocoons(Canvas canvas, RandomSource random) {
		for (int i = 0; i < COCOONS; i++) {
			double angle = random.nextDouble() * Mth.TWO_PI;
			double radius = 29.0 + 2.5 * random.nextDouble();
			double size = 1.2 + 0.9 * random.nextDouble();
			int centerX = Mth.floor(Math.cos(angle) * radius);
			int centerZ = Mth.floor(Math.sin(angle) * radius);
			if (Math.abs(centerX) < COCOON_CLEARANCE && centerZ < 0) {
				continue;
			}
			for (int x = -3; x <= 3; x++) {
				for (int z = -3; z <= 3; z++) {
					for (int y = 0; y < 4; y++) {
						double inside = (x * x + z * z) / (size * size) + Mth.square(y / (size * 1.5));
						if (inside < 1.0) {
							Block block = y < size * 0.9 ? FracturiaBlocks.HUMBLER_COCOON : FracturiaBlocks.ICHOR_CRUST;
							canvas.set(centerX + x, y, centerZ + z, block.defaultBlockState());
						}
					}
				}
			}
		}
	}

	private void altar(Canvas canvas) {
		int z = -BurrowShape.ALTAR_DISTANCE;
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				if (Math.abs(dx) + Math.abs(dz) < 4) {
					canvas.set(dx, 0, z + dz, FracturiaBlocks.PALESILT.defaultBlockState());
				} else {
					for (int y = 0; y < 3; y++) {
						canvas.set(dx, y, z + dz, FracturiaBlocks.HUMBLER_BONE.defaultBlockState());
					}
				}
			}
		}
		canvas.set(0, 1, z, FracturiaBlocks.HUMBLER_SHRINE.defaultBlockState().setValue(HumblerShrineBlock.FACING, front.getOpposite()));
	}

	/** Deux lumières de part et d'autre de l'entrée. */
	private static void lights(Canvas canvas) {
		for (int side = -1; side <= 1; side += 2) {
			int z = -Mth.floor(BurrowShape.ARENA_RADIUS) + 1;
			for (int y = 0; y < 6; y++) {
				canvas.set(side * 5, y, z, FracturiaBlocks.HUMBLER_BONE.defaultBlockState());
			}
			canvas.set(side * 5, 6, z, Blocks.SEA_LANTERN.defaultBlockState());
		}
	}
}
