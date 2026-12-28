package com.norako.fracturia.dimension.sift.worldgen;

import com.mojang.serialization.MapCodec;
import com.norako.fracturia.dimension.sift.structure.OutsideBurrowFilter;
import com.norako.fracturia.registry.FracturiaBlocks;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/** Le sol des salles de Lullaby Cave déborde des corniches et pend en dents. */
public record SiftHallEdgesFeature() implements Feature {
	public static final MapCodec<SiftHallEdgesFeature> CODEC = MapCodec.unit(new SiftHallEdgesFeature());
	private static final int CHUNK = 16;
	private static final int BOTTOM = -44;
	private static final int TOP = 40;
	private static final int DROP = 5;

	@Override
	public MapCodec<SiftHallEdgesFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
		int startX = origin.getX() & -CHUNK;
		int startZ = origin.getZ() & -CHUNK;
		// Les bords sont tous relevés avant de poser les dents : sinon une dent en ferait pousser une autre.
		Map<BlockPos, BlockState> teeth = new LinkedHashMap<>();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int x = startX; x < startX + CHUNK; x++) {
			for (int z = startZ; z < startZ + CHUNK; z++) {
				for (int y = TOP; y > BOTTOM; y--) {
					BlockState soil = level.getBlockState(pos.set(x, y, z));
					if (!isSoil(soil) || !level.getBlockState(pos.above()).isAir()) {
						continue;
					}
					for (Direction side : Direction.Plane.HORIZONTAL) {
						// Des dents de deux blocs, une paire sur deux ou trois.
						int along = side.getAxis() == Direction.Axis.X ? z : x;
						if (Math.floorMod(along >> 1, 3) != 0 && isDrop(level, pos.immutable().relative(side))
							&& OutsideBurrowFilter.isOutside(level, pos.immutable().relative(side))) {
							teeth.put(pos.immutable().relative(side), soil);
						}
					}
				}
			}
		}
		teeth.forEach((top, soil) -> {
			int length = 1 + random.nextInt(3);
			for (int n = 0; n < length; n++) {
				level.setBlock(top.below(n), soil, 2);
			}
		});
		return !teeth.isEmpty();
	}

	private static boolean isDrop(WorldGenLevel level, BlockPos over) {
		for (int n = -1; n < DROP; n++) {
			if (!level.getBlockState(over.below(n)).isAir()) {
				return false;
			}
		}
		return true;
	}

	private static boolean isSoil(BlockState state) {
		return state.is(FracturiaBlocks.EMBERSOIL) || state.is(FracturiaBlocks.DREAMMOSS) || state.is(FracturiaBlocks.DUSK_ECHORITE);
	}
}
