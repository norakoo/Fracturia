package com.norako.fracturia.dimension.sift.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.norako.fracturia.dimension.sift.block.HangingSoulwillowLeavesBlock;
import com.norako.fracturia.registry.FracturiaBlocks;
import com.norako.fracturia.registry.FracturiaTags;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * Saulâme : un tronc à racines, des plateaux de feuilles carrés et des rideaux qui pendent de leurs bords.
 */
public record SoulwillowFeature(Size size, boolean pale) implements Feature {
	public static final MapCodec<SoulwillowFeature> CODEC = RecordCodecBuilder.mapCodec(
		i -> i.group(
				Size.CODEC.fieldOf("size").forGetter(SoulwillowFeature::size),
				Codec.BOOL.optionalFieldOf("pale", false).forGetter(SoulwillowFeature::pale)
			)
			.apply(i, SoulwillowFeature::new)
	);

	public enum Size implements StringRepresentable {
		SMALL("small"),
		MEDIUM("medium"),
		GIANT("giant");

		private static final Codec<Size> CODEC = StringRepresentable.fromEnum(Size::values);
		private final String name;

		Size(String name) {
			this.name = name;
		}

		@Override
		public String getSerializedName() {
			return this.name;
		}
	}

	@Override
	public MapCodec<SoulwillowFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
		BlockState soil = level.getBlockState(origin.below());
		if (!soil.is(FracturiaTags.SIFT_GROUND) && !soil.is(BlockTags.SUPPORTS_VEGETATION)) {
			return false;
		}
		Shape shape = new Shape(random, this.pale);
		if (this.pale) {
			shape.weeping(this.size);
		} else {
			switch (this.size) {
				case SMALL -> shape.small();
				case MEDIUM -> shape.medium();
				case GIANT -> shape.giant();
			}
		}
		return shape.build(level, origin);
	}

	/** Les blocs d'un arbre, par rapport à son pied, calculés avant de toucher au monde. */
	private static final class Shape {
		/** Au-delà, une racine pendrait dans le vide : l'arbre ne pousse pas. */
		private static final int MAX_ROOT_DROP = 5;
		private final RandomSource random;
		private final Block log;
		private final Block foliage;
		private final Block curtain;
		private final Map<BlockPos, Direction.Axis> logs = new LinkedHashMap<>();
		private final Map<BlockPos, Integer> leaves = new LinkedHashMap<>();
		/** Haut de chaque rideau, et sa longueur. */
		private final Map<BlockPos, Integer> curtains = new LinkedHashMap<>();
		/** Pieds du tronc et des racines, à prolonger jusqu'au sol. */
		private final List<BlockPos> feet = new ArrayList<>();

		private Shape(RandomSource random, boolean pale) {
			this.random = random;
			this.log = pale ? FracturiaBlocks.PALE_SOULWILLOW_LOG : FracturiaBlocks.SOULWILLOW_LOG;
			this.foliage = pale ? FracturiaBlocks.PALE_SOULWILLOW_LEAVES : FracturiaBlocks.SOULWILLOW_LEAVES;
			this.curtain = pale ? FracturiaBlocks.HANGING_PALE_SOULWILLOW_LEAVES : FracturiaBlocks.HANGING_SOULWILLOW_LEAVES;
		}

		private void small() {
			int height = this.random.nextIntBetweenInclusive(4, 5);
			trunk(0, 0, 1, height);
			canopy(0, height - 1, 0, 2, 2, 0.5F, 1, 1);
		}

		private void medium() {
			int height = this.random.nextIntBetweenInclusive(10, 13);
			trunk(0, 0, 2, height);
			roots(0, 1, 4, 2);
			Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(this.random);
			branch(side, side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : 0, height - 6, 2, 2, 3, 1, 1);
			canopy(0, height - 1, 0, 4, 4, 0.42F, 2, 2);
		}

		private void giant() {
			int height = this.random.nextIntBetweenInclusive(22, 26);
			trunk(-1, -1, 3, height);
			roots(-1, 1, 9, 5);
			for (Direction side : Direction.Plane.HORIZONTAL) {
				branch(side, 1, height - this.random.nextIntBetweenInclusive(6, 11), this.random.nextIntBetweenInclusive(4, 6), 3, 5, 2, 1);
			}
			canopy(0, height - 2, 0, 6, 7, 0.34F, 2, 2, 1);
		}

		/** Saulâme pâle : un tronc nu, et un feuillage compact qui retombe tout autour. */
		private void weeping(Size size) {
			switch (size) {
				case SMALL -> {
					int height = this.random.nextIntBetweenInclusive(5, 7);
					trunk(0, 0, 1, height);
					veil(0, height - 1, 0, 2, 2, 3);
				}
				case MEDIUM -> {
					int height = this.random.nextIntBetweenInclusive(11, 16);
					trunk(0, 0, 2, height);
					roots(0, 1, 6, 4);
					Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(this.random);
					int out = side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : 0;
					int low = height - this.random.nextIntBetweenInclusive(4, 6);
					for (int n = 1; n <= 3; n++) {
						this.logs.put(new BlockPos(side.getStepX() * (out + n), low, side.getStepZ() * (out + n)), side.getAxis());
					}
					veil(side.getStepX() * (out + 3), low, side.getStepZ() * (out + 3), 2, 2, 4);
					veil(0, height - 1, 0, 3, 3, 6);
				}
				case GIANT -> {
					int height = this.random.nextIntBetweenInclusive(24, 30);
					trunk(-1, -1, 3, height);
					roots(-1, 1, 12, 9);
					Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(this.random);
					int low = height - this.random.nextIntBetweenInclusive(8, 11);
					for (int n = 1; n <= 5; n++) {
						this.logs.put(new BlockPos(side.getStepX() * (n + 1), low + n / 3, side.getStepZ() * (n + 1)), side.getAxis());
						this.logs.put(new BlockPos(side.getStepX() * (n + 1), low + n / 3 - 1, side.getStepZ() * (n + 1)), side.getAxis());
					}
					veil(side.getStepX() * 6, low + 1, side.getStepZ() * 6, 3, 3, 5);
					veil(0, height - 1, 0, 4, 4, 8);
				}
			}
		}

		/** Un bloc de feuilles aux coins rognés, dont les bords descendent en mèches de longueurs inégales. */
		private void veil(int x, int y, int z, int radius, int thickness, int drop) {
			for (Direction side : Direction.Plane.HORIZONTAL) {
				for (int n = 1; n < radius; n++) {
					this.logs.putIfAbsent(new BlockPos(x + side.getStepX() * n, y, z + side.getStepZ() * n), side.getAxis());
				}
			}
			for (int dx = -radius; dx <= radius; dx++) {
				for (int dz = -radius; dz <= radius; dz++) {
					int far = Math.max(Math.abs(dx), Math.abs(dz));
					boolean corner = Math.abs(dx) == radius && Math.abs(dz) == radius;
					if (corner && this.random.nextInt(3) > 0) {
						continue;
					}
					int top = y + thickness - 1 - (far == radius ? this.random.nextIntBetweenInclusive(corner ? 1 : 0, 2) : far == radius - 1 ? this.random.nextInt(2) : 0);
					int hem = far == radius ? this.random.nextInt(drop / 2 + 1) : 0;
					for (int layer = y - hem; layer <= top; layer++) {
						this.leaves.put(new BlockPos(x + dx, layer, z + dz), LeavesBlock.DECAY_DISTANCE);
					}
					if (far >= radius - 1 && this.random.nextFloat() < 0.85F) {
						this.curtains.put(new BlockPos(x + dx, y - hem - 1, z + dz), this.random.nextIntBetweenInclusive(1, drop - hem));
					}
				}
			}
		}

		private void trunk(int x, int z, int width, int height) {
			for (int dx = 0; dx < width; dx++) {
				for (int dz = 0; dz < width; dz++) {
					column(x + dx, z + dz, height);
				}
			}
		}

		private void column(int x, int z, int height) {
			this.feet.add(new BlockPos(x, 0, z));
			for (int y = 0; y < height; y++) {
				this.logs.put(new BlockPos(x, y, z), Direction.Axis.Y);
			}
		}

		/** Racines de hauteurs variées, collées au tronc qui va de min à max. */
		private void roots(int min, int max, int count, int maxHeight) {
			for (int n = 0; n < count; n++) {
				int along = this.random.nextIntBetweenInclusive(min, max);
				int across = this.random.nextBoolean() ? min - 1 : max + 1;
				boolean swap = this.random.nextBoolean();
				column(swap ? across : along, swap ? along : across, this.random.nextIntBetweenInclusive(1, maxHeight));
			}
		}

		/** Une branche qui monte un peu, terminée par un petit plateau de feuilles. */
		private void branch(Direction side, int start, int y, int length, int radius, int drop, int... layers) {
			for (int n = 1; n <= length; n++) {
				BlockPos pos = new BlockPos(side.getStepX() * (start + n), y + n / 3, side.getStepZ() * (start + n));
				this.logs.put(pos, side.getAxis());
				if (n % 3 == 0) {
					this.logs.put(pos.below(), side.getAxis());
				}
			}
			int end = start + length;
			canopy(side.getStepX() * end, y + length / 3 + 1, side.getStepZ() * end, radius, drop, 0.45F, layers);
		}

		/** Étages de feuilles de plus en plus étroits, aux coins rognés. L'étage du bas porte les rideaux. */
		private void canopy(int x, int y, int z, int radius, int drop, float curtainChance, int... layers) {
			for (int n = 1; n <= radius - 2; n++) {
				for (Direction side : Direction.Plane.HORIZONTAL) {
					this.logs.putIfAbsent(new BlockPos(x + side.getStepX() * n, y, z + side.getStepZ() * n), side.getAxis());
				}
			}
			int layerY = y;
			for (int layer = 0; layer < layers.length; layer++) {
				int reach = radius - layer * (radius > 2 ? 2 : 1);
				int[] notches = new int[4];
				Arrays.setAll(notches, n -> this.random.nextIntBetweenInclusive(1, Math.max(1, reach / 2)));
				for (int dx = -reach; dx <= reach; dx++) {
					for (int dz = -reach; dz <= reach; dz++) {
						int notch = notches[(dx > 0 ? 1 : 0) + (dz > 0 ? 2 : 0)];
						boolean cornerX = Math.abs(dx) > reach - notch && Math.abs(dz) == reach;
						boolean cornerZ = Math.abs(dz) > reach - notch && Math.abs(dx) == reach;
						if (reach > 1 && (cornerX || cornerZ)) {
							continue;
						}
						for (int k = 0; k < layers[layer]; k++) {
							this.leaves.put(new BlockPos(x + dx, layerY + k, z + dz), LeavesBlock.DECAY_DISTANCE);
						}
						boolean edge = Math.max(Math.abs(dx), Math.abs(dz)) == reach || Math.abs(dx) + Math.abs(dz) >= reach * 2 - notch;
						if (layer == 0 && edge && this.random.nextFloat() < curtainChance) {
							this.curtains.put(new BlockPos(x + dx, layerY - 1, z + dz), this.random.nextIntBetweenInclusive(1, drop));
						}
					}
				}
				layerY += layers[layer];
			}
		}

		/** Donne à chaque feuille sa distance au bois, et retire celles qui en sont trop loin : elles faneraient. */
		private void measureLeaves() {
			this.leaves.keySet().removeAll(this.logs.keySet());
			Map<BlockPos, Integer> distances = new HashMap<>();
			Queue<BlockPos> queue = new ArrayDeque<>(this.logs.keySet());
			this.logs.keySet().forEach(log -> distances.put(log, 0));
			while (!queue.isEmpty()) {
				BlockPos pos = queue.remove();
				int distance = distances.get(pos) + 1;
				for (Direction direction : Direction.values()) {
					BlockPos next = pos.relative(direction);
					if (distance < LeavesBlock.DECAY_DISTANCE && this.leaves.containsKey(next) && !distances.containsKey(next)) {
						distances.put(next, distance);
						queue.add(next);
					}
				}
			}
			this.leaves.keySet().retainAll(distances.keySet());
			this.leaves.replaceAll((pos, distance) -> distances.get(pos));
		}

		private boolean build(WorldGenLevel level, BlockPos origin) {
			for (BlockPos foot : List.copyOf(this.feet)) {
				int drop = 1;
				while (isFree(level, origin.offset(foot).below(drop))) {
					if (drop > MAX_ROOT_DROP) {
						return false;
					}
					this.logs.put(foot.below(drop), Direction.Axis.Y);
					drop++;
				}
			}
			for (Map.Entry<BlockPos, Direction.Axis> log : this.logs.entrySet()) {
				// Une racine peut s'enfoncer dans une pente, mais le reste du bois a besoin de place.
				if (log.getKey().getY() > 1 && !isFree(level, origin.offset(log.getKey()))) {
					return false;
				}
			}
			if (level.isOutsideBuildHeight(origin.getY() + this.leaves.keySet().stream().mapToInt(BlockPos::getY).max().orElse(0))) {
				return false;
			}

			measureLeaves();
			this.logs.forEach((pos, axis) -> set(level, origin.offset(pos), this.log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis)));
			this.leaves.forEach((pos, distance) -> set(level, origin.offset(pos), this.foliage.defaultBlockState().setValue(LeavesBlock.DISTANCE, distance)));
			this.curtains.forEach((pos, length) -> hang(level, origin.offset(pos), length));
			return true;
		}

		private void hang(WorldGenLevel level, BlockPos top, int length) {
			if (!level.getBlockState(top.above()).is(this.foliage)) {
				return;
			}
			int room = 0;
			while (room < length && level.getBlockState(top.below(room)).isAir()) {
				room++;
			}
			for (int n = 0; n < room; n++) {
				set(level, top.below(n), this.curtain.defaultBlockState().setValue(HangingSoulwillowLeavesBlock.TIP, n == room - 1));
			}
		}

		private static void set(WorldGenLevel level, BlockPos pos, BlockState state) {
			if (isFree(level, pos)) {
				level.setBlock(pos, state, 2);
			}
		}

		private static boolean isFree(WorldGenLevel level, BlockPos pos) {
			BlockState state = level.getBlockState(pos);
			return state.isAir() || state.is(BlockTags.REPLACEABLE_BY_TREES);
		}
	}
}
