package com.norako.fracturia.dimension.sift.structure;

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
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * Le Sculker nest, l'arène du Monarch : un sol de sculk, le trône et son éventail de plumes géantes, des cornes comme les siennes
 * et les cocons des Sculkers. Sous terre, le tout est dans une grande salle voûtée.
 */
public final class NestPiece extends StructurePiece {
	private static final Block OXIDIZED_COPPER = Blocks.COPPER_BLOCK.weathering().oxidized();

	/** Un peu plus large que le nid : les décors voisins savent ainsi qu'ils ne doivent pas y déborder. */
	private static final int MARGIN = 4;
	private static final int HEIGHT = 40;
	/** Sous l'arène, on comble les grottes sur cette épaisseur. */
	private static final int FOUNDATION = 8;

	private static final double CIRCLE_INNER = 8.0;
	private static final double CIRCLE_OUTER = 9.4;
	private static final double RAY_LENGTH = 16.5;
	private static final double RAY_LIGHT = 17.2;

	private static final int THRONE = 25;
	private static final double[] STEPS = {7.4, 6.2, 5.0};
	private static final int FEATHERS = 9;
	private static final double FEATHER_SPREAD = 21.5;

	/** Les cornes d'un côté : leur angle en degrés, puis la hauteur de leurs deux branches. L'autre côté est en miroir. */
	private static final int[][] HORNS = {{34, 4, 9}, {9, 3, 8}, {-17, 3, 7}, {-45, 2, 6}};
	private static final double HORN_DISTANCE = 33.8;
	private static final int[] COCOONS = {-4, 22, 46, 58, -31, -58, 184, 158, 134, 122, 211, 238, -74, 254};
	private static final int SPROUTS = 30;
	private static final int STALACTITES = 70;
	/** Jusqu'où chercher de la roche au-dessus de la voûte pour y accrocher une stalactite. */
	private static final int CEILING_SEARCH = 16;

	private final BlockPos center;
	private final Direction front;
	private final long seed;
	private final boolean cave;
	private final NestShape shape;

	/**
	 * @param center le premier bloc d'air au-dessus du sol, au milieu de l'arène
	 * @param front  le côté de l'entrée
	 */
	NestPiece(BlockPos center, Direction front, long seed, boolean cave) {
		super(FracturiaStructures.SCULKER_NEST_PIECE, 0, box(center));
		this.center = center;
		this.front = front;
		this.seed = seed;
		this.cave = cave;
		this.shape = new NestShape(seed);
	}

	public NestPiece(CompoundTag tag) {
		super(FracturiaStructures.SCULKER_NEST_PIECE, tag);
		center = new BlockPos(tag.getIntOr("x", 0), tag.getIntOr("y", 0), tag.getIntOr("z", 0));
		front = Direction.from2DDataValue(tag.getIntOr("front", 2));
		seed = tag.getLongOr("seed", 0L);
		cave = tag.getBooleanOr("cave", false);
		shape = new NestShape(seed);
	}

	private static BoundingBox box(BlockPos center) {
		int reach = NestShape.REACH + MARGIN;
		return new BoundingBox(center.getX() - reach, center.getY() - FOUNDATION - 2, center.getZ() - reach,
			center.getX() + reach, center.getY() + HEIGHT, center.getZ() + reach);
	}

	@Override
	protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
		tag.putInt("x", center.getX());
		tag.putInt("y", center.getY());
		tag.putInt("z", center.getZ());
		tag.putInt("front", front.get2DDataValue());
		tag.putLong("seed", seed);
		tag.putBoolean("cave", cave);
	}

	BlockPos center() {
		return center;
	}

	@Override
	public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator, RandomSource random, BoundingBox chunkBox, ChunkPos chunkPos, BlockPos reference) {
		NestCanvas canvas = new NestCanvas(level, chunkBox, center, front);
		for (int worldX = chunkBox.minX(); worldX <= chunkBox.maxX(); worldX++) {
			for (int worldZ = chunkBox.minZ(); worldZ <= chunkBox.maxZ(); worldZ++) {
				int dx = worldX - center.getX();
				int dz = worldZ - center.getZ();
				if (dx * dx + dz * dz > NestShape.REACH * NestShape.REACH) {
					continue;
				}
				int x = canvas.localX(dx, dz);
				int z = canvas.localZ(dx, dz);
				if (cave) {
					caveColumn(canvas, x, z);
				} else {
					openColumn(canvas, x, z, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, worldX, worldZ) - center.getY());
				}
				pattern(canvas, x, z);
			}
		}
		// Le même hasard dans chaque chunk : les décors à cheval sur deux chunks se raccordent
		RandomSource decor = RandomSource.create(seed);
		horns(canvas);
		throne(canvas);
		fan(canvas);
		cocoons(canvas, decor);
		sprouts(canvas, decor);
		if (cave) {
			stalactites(canvas, decor);
			mendBorders(canvas, chunkBox);
		}
	}

	// ---- Terrain

	private void openColumn(NestCanvas canvas, int x, int z, int terrain) {
		double beyond = shape.beyond(x, z);
		int ground = 0;
		if (shape.isEntrance(x, z)) {
			int climb = shape.entranceClimb(z);
			ground = Mth.clamp(terrain, -climb, climb);
		} else if (beyond >= 0.0) {
			ground = Mth.floor(shape.ground(x, z, beyond, terrain) + 0.5);
		}
		boolean sculk = shape.isSculk(x, z, beyond);
		if (ground == terrain && !sculk) {
			return;
		}
		for (int y = ground - FOUNDATION; y < ground; y++) {
			if (y == ground - 1 && beyond < 0.0 && shape.isBare(x, z)) {
				canvas.set(x, y, z, FracturiaBlocks.MUTED_GRAVEL);
			} else if (y >= ground - 2) {
				canvas.set(x, y, z, sculk ? Blocks.SCULK : FracturiaBlocks.HUSKDUST);
			} else {
				canvas.support(x, y, z, FracturiaBlocks.PALESILT);
			}
		}
		for (int y = ground; y < Math.min(HEIGHT, Math.max(ground, terrain) + 22); y++) {
			canvas.clear(x, y, z);
		}
	}

	/** Creuse la salle. Les grottes qui la touchent restent ouvertes : on entre par là. */
	private void caveColumn(NestCanvas canvas, int x, int z) {
		double dome = shape.dome(x, z);
		if (dome < 0.0) {
			return;
		}
		double beyond = shape.beyond(x, z);
		int ground = beyond < 0.0 ? 0 : Mth.floor(shape.ground(x, z, beyond, 3.0) + 0.5);
		boolean sculk = shape.isSculk(x, z, beyond);
		for (int y = -FOUNDATION; y < ground; y++) {
			if (y >= ground - 2) {
				canvas.set(x, y, z, sculk && !(beyond < 0.0 && y == ground - 1 && shape.isBare(x, z)) ? Blocks.SCULK : FracturiaBlocks.SOMNOLITH);
			} else {
				canvas.support(x, y, z, FracturiaBlocks.SOMNOLITH);
			}
		}
		int top = Mth.floor(dome);
		for (int y = ground; y < top; y++) {
			canvas.clear(x, y, z);
		}
		// Un lac au-dessus de la voûte ne doit pas s'y vider
		for (int y = Math.max(ground, top); y < top + 3; y++) {
			canvas.seal(x, y, z, FracturiaBlocks.SOMNOLITH);
		}
	}

	/**
	 * Un chunk voisin déjà fini a pu accrocher ses veines de sculk à la roche qu'on vient de creuser ici :
	 * on retire celles qui flottent.
	 */
	private void mendBorders(NestCanvas canvas, BoundingBox chunk) {
		for (int y = center.getY(); y < center.getY() + HEIGHT; y++) {
			for (int x = chunk.minX(); x <= chunk.maxX(); x++) {
				canvas.mend(new BlockPos(x, y, chunk.minZ() - 1));
				canvas.mend(new BlockPos(x, y, chunk.maxZ() + 1));
			}
			for (int z = chunk.minZ(); z <= chunk.maxZ(); z++) {
				canvas.mend(new BlockPos(chunk.minX() - 1, y, z));
				canvas.mend(new BlockPos(chunk.maxX() + 1, y, z));
			}
		}
	}

	/** Le motif où le Monarch atterrit : un cercle et quatre rayons. */
	private void pattern(NestCanvas canvas, int x, int z) {
		double away = Math.sqrt(Mth.square(x + 0.5) + Mth.square(z + 0.5));
		if (away > RAY_LENGTH) {
			return;
		}
		double turn = Mth.atan2(z + 0.5, x + 0.5) / Mth.TWO_PI * 8.0;
		double aside = Math.abs(turn - Math.round(turn)) * away * Mth.TWO_PI / 8.0;
		if (away < 1.5) {
			canvas.set(x, -1, z, Blocks.CHISELED_DEEPSLATE);
		} else if (away > CIRCLE_INNER && away < CIRCLE_OUTER) {
			canvas.set(x, -1, z, Blocks.DARK_PRISMARINE);
		} else if (aside < 0.62 * (1.15 - away / 17.5) + 0.15) {
			canvas.set(x, -1, z, away < 12.0 ? Blocks.DARK_PRISMARINE : OXIDIZED_COPPER);
		}
	}

	// ---- Décors

	/** Des cornes coudées comme les siennes, deux à deux en miroir, plantées tout autour de l'arène. */
	private void horns(NestCanvas canvas) {
		for (int i = 0; i < 8; i++) {
			double angle = Mth.TWO_PI * i / 8.0;
			canvas.set(Math.cos(angle) * RAY_LIGHT, -1.0, Math.sin(angle) * RAY_LIGHT, Blocks.VERDANT_FROGLIGHT);
		}
		for (int[] horn : HORNS) {
			double angle = horn[0] * Mth.DEG_TO_RAD;
			horn(canvas, angle, horn[1], horn[2], 1);
			horn(canvas, Math.PI - angle, horn[1], horn[2], -1);
		}
	}

	private void horn(NestCanvas canvas, double angle, int shortTall, int longTall, int side) {
		double cos = Math.cos(angle);
		double sin = Math.sin(angle);
		// Le long du bord de l'arène, dans un sens ou dans l'autre
		double alongX = -sin * side;
		double alongZ = cos * side;
		int base = Mth.floor(shape.ground(cos * HORN_DISTANCE, sin * HORN_DISTANCE, Math.max(0.0, shape.beyond(cos * HORN_DISTANCE, sin * HORN_DISTANCE)), 3.0) + 0.5);
		for (double out = -1.0; out <= 1.0; out += 0.5) {
			for (double along = -1.0; along <= 7.0; along += 0.5) {
				double x = cos * (HORN_DISTANCE + out) + alongX * along;
				double z = sin * (HORN_DISTANCE + out) + alongZ * along;
				for (int y = along <= 1.0 ? base - 4 : base + 4; y < base + 6; y++) {
					canvas.set(x, y, z, Blocks.POLISHED_DEEPSLATE);
				}
			}
		}
		branch(canvas, cos * HORN_DISTANCE - alongX * 0.5, sin * HORN_DISTANCE - alongZ * 0.5, cos, sin, alongX, alongZ, base + 6, shortTall);
		branch(canvas, cos * HORN_DISTANCE + alongX * 6.2, sin * HORN_DISTANCE + alongZ * 6.2, cos, sin, alongX, alongZ, base + 6, longTall);
	}

	private static void branch(NestCanvas canvas, double x, double z, double outX, double outZ, double alongX, double alongZ, int from, int tall) {
		for (int y = 0; y < tall; y++) {
			Block block = y == tall - 1 ? Blocks.VERDANT_FROGLIGHT : y == tall - 2 ? OXIDIZED_COPPER : y == tall - 3 ? Blocks.DARK_PRISMARINE : Blocks.POLISHED_DEEPSLATE;
			for (double out = -0.5; out <= 0.5; out++) {
				for (double along = -0.5; along <= 0.5; along++) {
					canvas.set(x + outX * out + alongX * along, from + y, z + outZ * out + alongZ * along, block);
				}
			}
		}
	}

	private static void throne(NestCanvas canvas) {
		for (int y = 0; y < STEPS.length; y++) {
			for (int x = -8; x < 8; x++) {
				for (int z = -8; z < 8; z++) {
					double away = Math.sqrt(Mth.square(x + 0.5) + Mth.square(z + 0.5));
					if (away < STEPS[y]) {
						canvas.set(x, y, THRONE + z, away > STEPS[y] - 1.1 ? Blocks.DARK_PRISMARINE : y == STEPS.length - 1 ? Blocks.DEEPSLATE_TILES : Blocks.POLISHED_DEEPSLATE);
					}
				}
			}
		}
		canvas.box(-2, 3, THRONE, 4, 2, 3, Blocks.POLISHED_DEEPSLATE);
		canvas.box(-2, 5, THRONE + 3, 4, 5, 1, Blocks.POLISHED_DEEPSLATE);
		for (int x : new int[]{-3, 2}) {
			canvas.box(x, 3, THRONE, 1, 4, 3, Blocks.DARK_PRISMARINE);
			canvas.box(x, 6, THRONE, 1, 1, 1, Blocks.VERDANT_FROGLIGHT);
		}
	}

	/** Neuf plumes géantes en éventail derrière le trône, une sur deux un peu en retrait. */
	private static void fan(NestCanvas canvas) {
		for (int i = 0; i < FEATHERS; i++) {
			int rank = i - FEATHERS / 2;
			double angle = rank * FEATHER_SPREAD * Mth.DEG_TO_RAD;
			double length = 20.5 - 0.38 * rank * rank;
			double sin = Math.sin(angle);
			double cos = Math.cos(angle);
			for (double up = 2.0; up < length; up += 0.3) {
				double way = up / length;
				double width = 1.65 * Math.min(1.0, (1.0 - way) * 4.0) * Math.min(1.0, 0.35 + way * 1.2);
				for (double side = -width; side <= width; side += 0.3) {
					Block block = way > 0.88 || way > 0.62 && Math.abs(side) < 0.3 ? Blocks.VERDANT_FROGLIGHT
						: way > 0.52 ? OXIDIZED_COPPER : way > 0.34 ? Blocks.PRISMARINE_BRICKS : Blocks.DARK_PRISMARINE;
					canvas.set(sin * up + cos * side, 4.0 + cos * up - sin * side, THRONE + 4.0 + i % 2, block);
				}
			}
		}
	}

	/** Les cocons où naissent les Sculkers. Leur fente est tournée vers le milieu de l'arène. */
	private static void cocoons(NestCanvas canvas, RandomSource random) {
		for (int degrees : COCOONS) {
			double angle = degrees * Mth.DEG_TO_RAD;
			double away = 27.6 + 1.4 * random.nextDouble();
			double size = 2.3 + 0.45 * random.nextDouble();
			double tall = size * 1.6;
			double cos = Math.cos(angle);
			double sin = Math.sin(angle);
			for (int x = -3; x <= 3; x++) {
				for (int z = -3; z <= 3; z++) {
					for (int y = 0; y < 8; y++) {
						double inside = (x * x + z * z) / (size * size) + Mth.square((y - tall * 0.75) / tall);
						if (inside < 1.0) {
							double toward = -(x * cos + z * sin);
							double aside = Math.abs(z * cos - x * sin);
							canvas.set(cos * away + x, y, sin * away + z, cocoon(y, tall, inside, toward, aside));
						}
					}
				}
			}
		}
	}

	private static Block cocoon(int y, double tall, double inside, double toward, double aside) {
		if (y < 1 || inside < 0.12) {
			return Blocks.SCULK;
		}
		if (toward > 0.6 && aside < 0.62 && y < tall * 1.25) {
			return Blocks.VERDANT_FROGLIGHT;
		}
		return y >= tall * 1.3 ? OXIDIZED_COPPER : Blocks.DARK_PRISMARINE;
	}

	/** De petites pousses de sculk au pied des cocons. */
	private void sprouts(NestCanvas canvas, RandomSource random) {
		for (int i = 0; i < SPROUTS; i++) {
			double angle = random.nextDouble() * Mth.TWO_PI;
			double away = 19.0 + 10.0 * random.nextDouble();
			double x = Math.cos(angle) * away;
			double z = Math.sin(angle) * away;
			if (!(Math.abs(x) < 9.0 && z > 0.0) && !shape.isEntrance(x, z)) {
				canvas.grow(Mth.floor(x), 0, Mth.floor(z), Blocks.SCULK_CATALYST);
			}
		}
	}

	private void stalactites(NestCanvas canvas, RandomSource random) {
		for (int i = 0; i < STALACTITES; i++) {
			double angle = random.nextDouble() * Mth.TWO_PI;
			double away = 35.0 * Math.sqrt(random.nextDouble());
			int length = 2 + random.nextInt(4);
			int x = Mth.floor(Math.cos(angle) * away);
			int z = Mth.floor(Math.sin(angle) * away);
			// Aucune au-dessus du trône et de son éventail
			if (Math.abs(x) < 20 && z > 20) {
				continue;
			}
			// Dans une grande grotte, la voûte est parfois ouverte : on s'accroche au vrai plafond, ou on renonce
			int vault = Mth.floor(shape.dome(x, z));
			int top = canvas.ceiling(x, vault, z, vault + CEILING_SEARCH);
			if (top < 0) {
				continue;
			}
			for (int down = 1; down <= length; down++) {
				canvas.set(x, top - down, z, down == length ? Blocks.VERDANT_FROGLIGHT : Blocks.SCULK);
			}
		}
	}
}
