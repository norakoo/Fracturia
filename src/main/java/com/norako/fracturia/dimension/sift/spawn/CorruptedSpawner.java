package com.norako.fracturia.dimension.sift.spawn;

import com.norako.fracturia.corruption.Corruption;
import com.norako.fracturia.corruption.variant.CorruptionVariant;
import com.norako.fracturia.dimension.sift.tide.SiftTide;
import com.norako.fracturia.registry.FracturiaBlocks;
import com.norako.fracturia.registry.FracturiaDimensions;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;

/**
 * Fait apparaître des créatures corrompues à la surface du Sift, à toute heure, et deux fois plus pendant l'Endurance.
 * Elles n'apparaissent que sur le sol naturel : une base construite avec d'autres blocs est à l'abri.
 */
public final class CorruptedSpawner {
	private static final int INTERVAL = 80;
	private static final int ATTEMPTS = 6;
	private static final double COUNT_RANGE = 64.0;
	private static final int MIN_DISTANCE = 24;
	private static final int MAX_DISTANCE = 48;

	private CorruptedSpawner() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			ServerLevel sift = server.getLevel(FracturiaDimensions.THE_SIFT);
			if (sift == null || server.getTickCount() % INTERVAL != 0 || sift.getDifficulty() == Difficulty.PEACEFUL
					|| !sift.getGameRules().get(GameRules.SPAWN_MOBS) || !sift.getGameRules().get(GameRules.SPAWN_MONSTERS)) {
				return;
			}
			for (ServerPlayer player : sift.players()) {
				if (!player.isSpectator() && player.isAlive()) {
					spawnNear(sift, player);
				}
			}
		});
	}

	private static void spawnNear(ServerLevel level, ServerPlayer player) {
		int nearby = level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(COUNT_RANGE), Corruption::isCorrupted).size();
		if (nearby >= SiftTide.current(level).maxCorrupted()) {
			return;
		}
		RandomSource random = level.getRandom();
		CorruptionVariant variant = pick(level, random);
		if (variant == null) {
			return;
		}
		for (int attempt = 0; attempt < ATTEMPTS; attempt++) {
			float angle = random.nextFloat() * Mth.TWO_PI;
			int distance = random.nextIntBetweenInclusive(MIN_DISTANCE, MAX_DISTANCE);
			int x = player.getBlockX() + Math.round(Mth.cos(angle) * distance);
			int z = player.getBlockZ() + Math.round(Mth.sin(angle) * distance);
			if (!level.isPositionEntityTicking(new BlockPos(x, player.getBlockY(), z))) {
				continue;
			}
			BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
			if (Math.abs(pos.getY() - player.getY()) < COUNT_RANGE && isNaturalGround(level.getBlockState(pos.below()))
					&& level.getNearestPlayer(x + 0.5, pos.getY(), z + 0.5, MIN_DISTANCE, false) == null && spawn(level, variant, pos)) {
				return;
			}
		}
	}

	/** Tire une variante au hasard, selon sa fréquence dans le Sift. */
	private static @Nullable CorruptionVariant pick(ServerLevel level, RandomSource random) {
		List<CorruptionVariant> variants = level.registryAccess().lookupOrThrow(CorruptionVariant.REGISTRY).stream()
			.filter(variant -> variant.sift().weight() > 0)
			.toList();
		int total = variants.stream().mapToInt(variant -> variant.sift().weight()).sum();
		if (total == 0) {
			return null;
		}
		int roll = random.nextInt(total);
		for (CorruptionVariant variant : variants) {
			roll -= variant.sift().weight();
			if (roll < 0) {
				return variant;
			}
		}
		return null;
	}

	private static boolean isNaturalGround(BlockState state) {
		return state.is(FracturiaBlocks.DREAMMOSS) || state.is(FracturiaBlocks.ECHORITE);
	}

	private static boolean spawn(ServerLevel level, CorruptionVariant variant, BlockPos pos) {
		if (!(variant.entity().create(level, EntitySpawnReason.NATURAL) instanceof Mob mob)) {
			return false;
		}
		mob.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.getRandom().nextFloat() * 360.0F, 0.0F);
		if (!level.noCollision(mob)) {
			return false;
		}
		mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.NATURAL, null);
		mob.getSelfAndPassengers().forEach(CorruptedSpawner::corrupt);
		level.addFreshEntityWithPassengers(mob);
		return true;
	}

	private static void corrupt(Entity entity) {
		if (entity instanceof Mob mob) {
			Corruption.corrupt(mob);
		}
	}
}
