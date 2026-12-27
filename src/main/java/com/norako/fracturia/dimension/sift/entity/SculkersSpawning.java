package com.norako.fracturia.dimension.sift.entity;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.registry.FracturiaTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;

/** Où les Sculkers apparaissent : chez eux en surface et dans leur grotte ; ailleurs sous terre, près du Sculk ; et très rarement dans les biomes chauds. */
public final class SculkersSpawning {
	private static final Identifier SURFACE_HOME = Fracturia.id("humbler_huskland");
	private static final Identifier CAVE_HOME = Fracturia.id("lullaby_cave");
	/** Combien d'une même espèce vivent au même endroit, au plus. */
	private static final int MAX_NEARBY = 2;
	/** Dans les biomes chauds, ils sont seuls, et une seule tentative sur ce nombre réussit. */
	private static final int RARE = 15;
	/** Dans les autres grottes, ils restent près du Sculk : jusqu'à cette distance, en blocs, à l'horizontale et à la verticale. */
	private static final int SCULK_RANGE = 6;
	private static final int SCULK_HEIGHT = 3;

	private SculkersSpawning() {
	}

	public static boolean isAtHome(Class<? extends Mob> species, ServerLevelAccessor level, BlockPos pos, RandomSource random) {
		Holder<Biome> biome = level.getBiome(pos);
		int maxSurface = 0;
		if (biome.is(SURFACE_HOME)) {
			maxSurface = MAX_NEARBY;
		} else if (biome.is(FracturiaTags.WARM_SIFT) && random.nextInt(RARE) == 0) {
			maxSurface = 1;
		}
		return SiftersSpawning.canSettle(species, level, pos, maxSurface, MAX_NEARBY)
			&& (maxSurface > 0 || biome.is(CAVE_HOME) || isNearSculk(level, pos));
	}

	private static boolean isNearSculk(ServerLevelAccessor level, BlockPos pos) {
		for (BlockPos near : BlockPos.betweenClosed(pos.offset(-SCULK_RANGE, -SCULK_HEIGHT, -SCULK_RANGE), pos.offset(SCULK_RANGE, SCULK_HEIGHT, SCULK_RANGE))) {
			if (level.hasChunkAt(near) && level.getBlockState(near).is(Blocks.SCULK)) {
				return true;
			}
		}
		return false;
	}
}
