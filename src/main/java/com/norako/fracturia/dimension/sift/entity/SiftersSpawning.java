package com.norako.fracturia.dimension.sift.entity;

import com.norako.fracturia.registry.FracturiaTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/**
 * Où les Sifteurs apparaissent d'eux-mêmes. Le jeu limite le nombre de monstres autour d'un joueur, grottes comprises :
 * sans règle à part, elles prendraient presque toutes les places et la surface semblerait vide.
 */
public final class SiftersSpawning {
	/** Au-delà de cette profondeur sous la surface, on est dans une grotte. */
	private static final int CAVE_DEPTH = 8;
	/** Distance à laquelle on compte les voisins. Dans les grottes, ils sont bien plus dispersés. */
	private static final double SURFACE_RANGE = 32.0;
	private static final double CAVE_RANGE = 64.0;
	/** On compte sur toute la hauteur : des grottes superposées se partagent les mêmes places. */
	private static final double WHOLE_HEIGHT = 400.0;

	/** Un Sifteur sur ce nombre échappe à la limite de monstres du jeu : elle passe ainsi de 70 à environ 105. */
	private static final int EXTRA_EVERY = 3;

	private SiftersSpawning() {
	}

	/**
	 * Vrai pour un Sifter sur le sol naturel du Sift, hors des biomes des autres familles, s'il reste de la place pour son espèce.
	 *
	 * @param max     combien vivent au même endroit en surface, au plus
	 * @param maxHome la même chose dans ses biomes préférés
	 * @param maxCave combien vivent dans les grottes du même endroit, au plus
	 */
	public static boolean canSettle(Class<? extends Mob> species, ServerLevelAccessor level, BlockPos pos, int max, int maxHome, int maxCave) {
		Holder<Biome> biome = level.getBiome(pos);
		return !biome.is(FracturiaTags.WITHOUT_SIFTERS)
			&& canSettle(species, level, pos, biome.is(FracturiaTags.SEEDLING_HOMES) ? maxHome : max, maxCave);
	}

	/**
	 * La même chose pour une espèce qui choisit elle-même ses biomes.
	 *
	 * @param max combien vivent au même endroit en surface, au plus ; 0 si elle n'y vit pas
	 */
	public static boolean canSettle(Class<? extends Mob> species, ServerLevelAccessor level, BlockPos pos, int max, int maxCave) {
		BlockState ground = level.getBlockState(pos.below());
		if (!ground.is(FracturiaTags.SIFT_GROUND) && !ground.is(FracturiaTags.SCULK_SPREADS_ON)) {
			return false;
		}
		boolean cave = isCave(level, pos);
		int room = cave ? maxCave : max;
		double range = cave ? CAVE_RANGE : SURFACE_RANGE;
		AABB around = new AABB(pos).inflate(range, WHOLE_HEIGHT, range);
		return level.getEntitiesOfClass(species, around, mob -> isCave(level, mob.blockPosition()) == cave).size() < room;
	}

	/** Vrai pour ceux qui vivent en plus de la limite du jeu. Les Fredonneurs et les Sculkers en font tous partie : ils ne prennent la place d'aucun Sifter. */
	public static boolean isExtra(Mob mob) {
		return mob instanceof Humbler || mob instanceof Sculker || mob instanceof SiftCreature && mob.getId() % EXTRA_EVERY == 0;
	}

	private static boolean isCave(ServerLevelAccessor level, BlockPos pos) {
		return pos.getY() < level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) - CAVE_DEPTH;
	}
}
