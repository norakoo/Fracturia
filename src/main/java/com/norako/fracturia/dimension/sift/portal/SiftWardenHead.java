package com.norako.fracturia.dimension.sift.portal;

import com.norako.fracturia.dimension.sift.block.HangingSoulwillowLeavesBlock;
import com.norako.fracturia.registry.FracturiaBlocks;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * La butte du portail du Sift : une tête de Warden en terre, avec ses deux oreilles, dont la membrane est le visage.
 * Dans les plans, a va vers la droite de celui qui regarde la tête, y vers le haut et d vers lui.
 */
public final class SiftWardenHead {
	private static final int HALF_WIDTH = 12;
	private static final int HEIGHT = 17;
	private static final int DEPTH = 11;
	/** La membrane est en retrait de la façade. */
	private static final int MEMBRANE_DEPTH = -2;
	private static final int STEPS = 3;
	/** Le bas de la membrane. */
	private static final int JAW_START = -6;
	private static final int JAW_END = 5;
	private static final int PLAZA = 17;
	private static final int FOUNDATION = 14;
	/** Le bas de l'oreille, puis sa forme : la première colonne touche la tête, la première ligne est le haut. */
	private static final int EAR_BOTTOM = 6;
	private static final int EAR_FRONT = -1;
	private static final int EAR_BACK = -3;
	private static final String[] EAR = {
		"..........##..",
		"......#...###.",
		"......##..###.",
		"......##..###.",
		"..##..##..###.",
		"..##..##.####.",
		"..###.##.###..",
		"...##.######.#",
		"...##########.",
		"....#######...",
		"##..####.####.",
		"#######..###..",
		"###########...",
		"##########....",
		"#######.......",
		"####..........",
	};
	/** Les arbres qui débordent sur la tête sont retirés en entier, jusqu'à cette quantité de blocs. */
	private static final int MAX_TREE_BLOCKS = 6000;

	private final ServerLevel level;
	private final RandomSource random;
	private final BlockPos base;
	private final Direction front;
	private final Direction right;
	private final Set<BlockPos> earth = new LinkedHashSet<>();
	private final Set<BlockPos> membrane = new LinkedHashSet<>();

	private SiftWardenHead(ServerLevel level, BlockPos base, Direction front) {
		this.level = level;
		this.random = level.getRandom();
		this.base = base;
		this.front = front;
		this.right = front.getCounterClockWise();
	}

	/** Dresse la tête et renvoie son ouverture. base est la première couche d'air, au milieu de la façade. */
	public static SiftGate build(ServerLevel level, BlockPos base, Direction front) {
		SiftWardenHead head = new SiftWardenHead(level, base, front);
		head.fellTrees();
		head.plaza();
		head.skull();
		head.ear(1);
		head.ear(-1);
		head.placeEarth();
		head.steps();
		head.placeMembrane();
		return new SiftGate(head.at(JAW_START, STEPS, MEMBRANE_DEPTH), head.at(JAW_END, STEPS, MEMBRANE_DEPTH), front);
	}

	private BlockPos at(int a, int y, int d) {
		return this.base.relative(this.right, a).above(y).relative(this.front, d);
	}

	/** La forme de la membrane, en haut et en bas plus étroite, comme une mâchoire. */
	private static boolean isOpening(int a, int y) {
		int row = y - STEPS;
		return switch (row) {
			case 0 -> a >= JAW_START && a <= JAW_END;
			case 9 -> a >= -1 && a <= 6;
			default -> row > 0 && row < 9 && a >= -8 && a <= 7;
		};
	}

	/** Une couronne coupée en deux flotterait devant la membrane. */
	private void fellTrees() {
		Queue<BlockPos> queue = new ArrayDeque<>();
		Set<BlockPos> felled = new HashSet<>();
		int reach = PLAZA + 8;
		for (BlockPos pos : BlockPos.betweenClosed(at(-reach, 0, -DEPTH - 2), at(reach, HEIGHT + 8, PLAZA))) {
			if (isTree(pos) && felled.add(pos.immutable())) {
				queue.add(pos.immutable());
			}
		}
		while (!queue.isEmpty() && felled.size() < MAX_TREE_BLOCKS) {
			BlockPos center = queue.remove();
			for (BlockPos near : BlockPos.betweenClosed(center.offset(-1, -1, -1), center.offset(1, 1, 1))) {
				if (isTree(near) && felled.add(near.immutable())) {
					queue.add(near.immutable());
				}
			}
		}
		felled.forEach(pos -> set(pos, Blocks.AIR.defaultBlockState()));
	}

	private boolean isTree(BlockPos pos) {
		BlockState state = this.level.getBlockState(pos);
		return state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES) || state.getBlock() instanceof HangingSoulwillowLeavesBlock;
	}

	/** Un parvis de terre devant et autour de la tête, soutenu s'il avance dans le vide. */
	private void plaza() {
		for (int a = -PLAZA - 6; a <= PLAZA + 6; a++) {
			for (int d = -DEPTH - 2; d <= PLAZA; d++) {
				float edge = 1.0F - Mth.square(a / (PLAZA + 6.5F)) - Mth.square(Math.max(d, 0) / (PLAZA + 0.5F)) + (this.random.nextFloat() - 0.5F) * 0.1F;
				if (edge <= 0.0F) {
					continue;
				}
				for (int y = HEIGHT + 4; y >= 0; y--) {
					set(at(a, y, d), Blocks.AIR.defaultBlockState());
				}
				boolean mossy = edge < 0.25F || d < 3 && Math.abs(a) > HALF_WIDTH - 2;
				Block soil = mossy ? FracturiaBlocks.DREAMMOSS : patch(a, d) ? FracturiaBlocks.PALESILT : FracturiaBlocks.EMBERSOIL;
				set(at(a, -1, d), soil.defaultBlockState());
				int depth = 2 + Math.round(edge * FOUNDATION);
				for (int n = 2; n <= depth; n++) {
					if (!this.level.getBlockState(at(a, -n, d)).isSolidRender()) {
						set(at(a, -n, d), (n < 4 ? FracturiaBlocks.EMBERSOIL : FracturiaBlocks.ECHORITE).defaultBlockState());
					}
				}
				plant(at(a, 0, d), mossy, d > 0 && Math.abs(a) < 7);
			}
		}
	}

	/** Des taches larges de quelques blocs, toujours les mêmes à un endroit donné. */
	private boolean patch(int a, int d) {
		return Mth.sin((this.base.getX() + a) * 0.55F) + Mth.sin((this.base.getZ() + d) * 0.7F + a * 0.3F) > 0.75F;
	}

	private void plant(BlockPos pos, boolean mossy, boolean path) {
		if (path || this.random.nextFloat() > (mossy ? 0.4F : 0.12F)) {
			return;
		}
		Block plant = mossy ? FracturiaBlocks.CHORAL_GRASS : this.random.nextInt(3) == 0 ? FracturiaBlocks.CHIMEBLOOM : FracturiaBlocks.EMBERGRASS;
		set(pos, plant.defaultBlockState());
	}

	private void skull() {
		for (int a = -HALF_WIDTH; a < HALF_WIDTH; a++) {
			int fromSide = Math.min(a + HALF_WIDTH, HALF_WIDTH - 1 - a);
			for (int d = -DEPTH; d <= 0; d++) {
				int fromEdge = Math.min(fromSide, d + DEPTH);
				int top = HEIGHT - 1 - (fromEdge == 0 ? 2 : fromEdge < 3 ? 1 : 0) + (a > -5 && a < 6 ? 1 : 0);
				for (int y = 0; y <= top; y++) {
					if (isOpening(a, y) && d >= MEMBRANE_DEPTH) {
						if (d == MEMBRANE_DEPTH) {
							this.membrane.add(at(a, y, d));
						}
					} else if (!(fromSide == 0 && d == 0)) {
						this.earth.add(at(a, y, d));
					}
				}
			}
		}
		// Des corniches qui dépassent des joues, sous les oreilles et au-dessus.
		int[][] ledges = {{4, 3, 0}, {2, 2, -2}, {HEIGHT - 2, 1, -5}};
		for (int side : new int[]{-1, 1}) {
			for (int[] ledge : ledges) {
				for (int out = 0; out < ledge[1] + (side > 0 ? 1 : 0); out++) {
					for (int d = ledge[2] - 4; d <= ledge[2]; d++) {
						this.earth.add(at(column(side, out), ledge[0], d));
					}
				}
			}
		}
	}

	/** La colonne à out blocs de la joue : la tête a une largeur paire. */
	private static int column(int side, int out) {
		return side > 0 ? HALF_WIDTH + out : -HALF_WIDTH - 1 - out;
	}

	private void ear(int side) {
		for (int row = 0; row < EAR.length; row++) {
			for (int out = 0; out < EAR[row].length(); out++) {
				if (EAR[row].charAt(out) == '#') {
					for (int d = EAR_BACK; d <= EAR_FRONT; d++) {
						this.earth.add(at(column(side, out), EAR_BOTTOM + EAR.length - 1 - row, d));
					}
				}
			}
		}
	}

	/** De la mousse sur tout ce qui voit le ciel, du limon par endroits autour de la membrane, de la roche au pied. */
	private void placeEarth() {
		Map<BlockPos, Block> blocks = new LinkedHashMap<>();
		for (BlockPos pos : this.earth) {
			int y = pos.getY() - this.base.getY();
			Block block = FracturiaBlocks.EMBERSOIL;
			if (!isEarthAbove(pos) && !this.membrane.contains(pos.above()) && y > STEPS) {
				block = FracturiaBlocks.DREAMMOSS;
			} else if (nearMembrane(pos) && this.random.nextInt(3) == 0) {
				block = FracturiaBlocks.PALESILT;
			} else if (y < 2 && this.random.nextInt(2 + y * 2) == 0) {
				block = FracturiaBlocks.ECHORITE;
			}
			blocks.put(pos, block);
		}
		blocks.forEach((pos, block) -> set(pos, block.defaultBlockState()));
		blocks.forEach((pos, block) -> {
			if (block == FracturiaBlocks.DREAMMOSS && this.random.nextInt(6) == 0 && this.level.getBlockState(pos.above()).isAir()) {
				set(pos.above(), FracturiaBlocks.CHORAL_GRASS.defaultBlockState());
			}
		});
	}

	/** La mousse ne pousse qu'à l'air libre : ni sous une branche d'oreille, ni sous une corniche. */
	private boolean isEarthAbove(BlockPos pos) {
		for (int n = 1; n <= 4; n++) {
			if (this.earth.contains(pos.above(n))) {
				return true;
			}
		}
		return false;
	}

	private boolean nearMembrane(BlockPos pos) {
		BlockPos plane = pos.relative(this.front, MEMBRANE_DEPTH - (pos.subtract(this.base).get(this.front.getAxis()) * this.front.getAxisDirection().getStep()));
		for (Direction side : new Direction[]{this.right, this.right.getOpposite(), Direction.UP, Direction.DOWN}) {
			if (this.membrane.contains(plane.relative(side)) || this.membrane.contains(plane.relative(side, 2))) {
				return true;
			}
		}
		return false;
	}

	/** Des marches larges et irrégulières, qui descendent de la membrane au parvis. */
	private void steps() {
		for (int y = STEPS - 1; y >= 0; y--) {
			int down = STEPS - 1 - y;
			for (int a = -7 - down * 2; a <= 6 + down * 2; a++) {
				int reach = 1 + down * 3 + Math.floorMod(Math.floorDiv(a, 3) * 7 + y * 5, 3);
				for (int d = 1; d <= reach; d++) {
					Block block = patch(a + y * 5, d) || d == reach ? FracturiaBlocks.PALESILT : FracturiaBlocks.EMBERSOIL;
					set(at(a, y, d), block.defaultBlockState());
				}
			}
		}
	}

	private void placeMembrane() {
		for (BlockPos pos : this.membrane) {
			set(pos, FracturiaBlocks.SIFT_MEMBRANE.defaultBlockState());
		}
		for (BlockPos pos : this.membrane) {
			set(pos, FracturiaBlocks.SIFT_MEMBRANE.stateAt(this.level, pos, this.right.getAxis()));
		}
	}

	private void set(BlockPos pos, BlockState state) {
		this.level.setBlock(pos, state, Block.UPDATE_CLIENTS);
	}
}
