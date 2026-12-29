package com.norako.fracturia.dimension.sift.spawn;

import com.norako.fracturia.dimension.sift.entity.harmonizer.Harmonizer;
import com.norako.fracturia.dimension.sift.tide.SiftTide;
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
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Fait apparaître un Harmonizer à la surface du Sift, très rarement, et plus souvent pendant l'Endurance.
 * Comme les autres Sifters, il évite les biomes des autres familles.
 * Il ne passe pas par l'apparition normale du jeu, où même la plus petite chance en donnerait beaucoup trop.
 */
public final class HarmonizerSpawner {
	/** Une chance par minute et par joueur : environ une Endurance sur quatre, et une journée sur quinze le reste du temps. */
	private static final int INTERVAL = 1200;
	private static final float ENDURANCE_CHANCE = 0.055F;
	private static final float CHANCE = 0.005F;

	private static final int ATTEMPTS = 16;
	private static final int MIN_DISTANCE = 24;
	private static final int MAX_DISTANCE = 40;
	private static final int MAX_CLIMB = 32;
	/** Jamais deux dans les mêmes parages. */
	private static final double ALONE_RANGE = 128.0;

	private HarmonizerSpawner() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			ServerLevel sift = server.getLevel(FracturiaDimensions.THE_SIFT);
			if (sift == null || server.getTickCount() % INTERVAL != 0 || sift.getDifficulty() == Difficulty.PEACEFUL
					|| !sift.getGameRules().get(GameRules.SPAWN_MOBS) || !sift.getGameRules().get(GameRules.SPAWN_MONSTERS)) {
				return;
			}
			float chance = SiftTide.current(sift) == SiftTide.ENDURANCE ? ENDURANCE_CHANCE : CHANCE;
			for (ServerPlayer player : sift.players()) {
				if (!player.isSpectator() && player.isAlive() && sift.getRandom().nextFloat() < chance) {
					spawnNear(sift, player);
				}
			}
		});
	}

	/** Vrai s'il a trouvé une place. */
	public static boolean spawnNear(ServerLevel level, ServerPlayer player) {
		if (!level.getEntitiesOfClass(Harmonizer.class, player.getBoundingBox().inflate(ALONE_RANGE)).isEmpty()) {
			return false;
		}
		RandomSource random = level.getRandom();
		for (int attempt = 0; attempt < ATTEMPTS; attempt++) {
			float angle = random.nextFloat() * Mth.TWO_PI;
			int distance = random.nextIntBetweenInclusive(MIN_DISTANCE, MAX_DISTANCE);
			int x = player.getBlockX() + Math.round(Mth.cos(angle) * distance);
			int z = player.getBlockZ() + Math.round(Mth.sin(angle) * distance);
			if (!level.isPositionEntityTicking(new BlockPos(x, player.getBlockY(), z))) {
				continue;
			}
			BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
			if (Math.abs(pos.getY() - player.getY()) <= MAX_CLIMB && level.getBlockState(pos.below()).is(FracturiaTags.SIFT_GROUND)
					&& !level.getBiome(pos).is(FracturiaTags.WITHOUT_SIFTERS)
					&& !BossArena.isReserved(level, pos) && level.getNearestPlayer(x + 0.5, pos.getY(), z + 0.5, MIN_DISTANCE, false) == null && spawn(level, pos)) {
				return true;
			}
		}
		return false;
	}

	private static boolean spawn(ServerLevel level, BlockPos pos) {
		Harmonizer harmonizer = FracturiaEntities.HARMONIZER.create(level, EntitySpawnReason.NATURAL);
		if (harmonizer == null) {
			return false;
		}
		harmonizer.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.getRandom().nextFloat() * 360.0F, 0.0F);
		if (!level.noCollision(harmonizer)) {
			return false;
		}
		harmonizer.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.NATURAL, null);
		return level.addFreshEntity(harmonizer);
	}
}
