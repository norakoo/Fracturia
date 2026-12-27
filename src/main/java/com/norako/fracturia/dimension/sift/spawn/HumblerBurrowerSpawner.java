package com.norako.fracturia.dimension.sift.spawn;

import com.norako.fracturia.dimension.sift.entity.humbler_burrower.HumblerBurrower;
import com.norako.fracturia.registry.FracturiaDimensions;
import com.norako.fracturia.registry.FracturiaEntities;
import com.norako.fracturia.registry.FracturiaTags;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Fait apparaître un Humbler Burrower là où vivent les Fredonneurs : dans les grottes du Sift et les Fungal Sporefields.
 * Il est très rare, et toujours seul. Il sort de terre assez près d'un joueur pour qu'il le voie.
 */
public final class HumblerBurrowerSpawner {
	/** Une chance par minute et par joueur qui se trouve là où il vit : environ une par heure. */
	private static final int INTERVAL = 1200;
	private static final float CHANCE = 0.015F;

	private static final int ATTEMPTS = 40;
	private static final int MIN_DISTANCE = 10;
	private static final int MAX_DISTANCE = 22;
	/** Dans les grottes, on cherche un sol à moins de cette différence de hauteur. */
	private static final int CLIMB = 8;
	private static final int CAVE_DEPTH = 8;
	/** Jamais deux dans les mêmes parages. */
	private static final double ALONE_RANGE = 128.0;

	private HumblerBurrowerSpawner() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			ServerLevel sift = server.getLevel(FracturiaDimensions.THE_SIFT);
			if (sift == null || server.getTickCount() % INTERVAL != INTERVAL / 2 || sift.getDifficulty() == Difficulty.PEACEFUL
					|| !sift.getGameRules().get(GameRules.SPAWN_MOBS) || !sift.getGameRules().get(GameRules.SPAWN_MONSTERS)) {
				return;
			}
			for (ServerPlayer player : sift.players()) {
				if (!player.isSpectator() && player.isAlive() && isHome(sift, player.blockPosition()) && sift.getRandom().nextFloat() < CHANCE) {
					spawnNear(sift, player);
				}
			}
		});
	}

	/** Vrai s'il a trouvé une place. */
	public static boolean spawnNear(ServerLevel level, ServerPlayer player) {
		if (!level.getEntitiesOfClass(HumblerBurrower.class, player.getBoundingBox().inflate(ALONE_RANGE)).isEmpty()) {
			return false;
		}
		RandomSource random = level.getRandom();
		for (int attempt = 0; attempt < ATTEMPTS; attempt++) {
			float angle = random.nextFloat() * Mth.TWO_PI;
			int distance = random.nextIntBetweenInclusive(MIN_DISTANCE, MAX_DISTANCE);
			BlockPos start = player.blockPosition().offset(Math.round(Mth.cos(angle) * distance), CLIMB, Math.round(Mth.sin(angle) * distance));
			if (level.isPositionEntityTicking(start) && spawnBelow(level, start, player)) {
				return true;
			}
		}
		return false;
	}

	private static boolean spawnBelow(ServerLevel level, BlockPos start, ServerPlayer player) {
		for (int down = 0; down <= 2 * CLIMB; down++) {
			BlockPos pos = start.below(down);
			if (isGround(level.getBlockState(pos.below())) && isHome(level, pos) && !BossArena.isReserved(level, pos) && spawn(level, pos, player)) {
				return true;
			}
		}
		return false;
	}

	private static boolean isGround(BlockState state) {
		return state.is(FracturiaTags.SIFT_GROUND) || state.is(FracturiaTags.SCULK_SPREADS_ON);
	}

	private static boolean isHome(ServerLevel level, BlockPos pos) {
		boolean cave = pos.getY() < level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) - CAVE_DEPTH;
		return cave || level.getBiome(pos).is(HumblerBurrower.HOME);
	}

	private static boolean spawn(ServerLevel level, BlockPos pos, ServerPlayer player) {
		HumblerBurrower burrower = FracturiaEntities.HUMBLER_BURROWER.create(level, EntitySpawnReason.NATURAL);
		if (burrower == null) {
			return false;
		}
		burrower.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.0F, 0.0F);
		if (!level.noCollision(burrower) || level.containsAnyLiquid(burrower.getBoundingBox()) || !burrower.hasLineOfSight(player)) {
			return false;
		}
		burrower.turnTo(player, 180.0F);
		burrower.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.NATURAL, null);
		return level.addFreshEntity(burrower);
	}
}
