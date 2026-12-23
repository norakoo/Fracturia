package com.norako.fracturia.dimension.sift.soul;

import com.norako.fracturia.dimension.sift.entity.WanderingSoul;
import com.norako.fracturia.registry.FracturiaDimensions;
import com.norako.fracturia.registry.FracturiaEntities;
import com.norako.fracturia.registry.FracturiaEnvironmentAttributes;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Fait apparaître les âmes sauvages pendant l'Endurance, et laisse sur place celles d'un joueur qui meurt.
 */
public final class SoulEvents {
	private static final int SPAWN_INTERVAL = 40;
	private static final int SPAWN_ATTEMPTS = 4;
	/** Nombre d'âmes sauvages autour d'un joueur, au plus. */
	private static final int MAX_NEARBY = 10;
	private static final double COUNT_RANGE = 48.0;
	private static final int MIN_DISTANCE = 12;
	private static final int MAX_DISTANCE = 36;

	private SoulEvents() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			ServerLevel sift = server.getLevel(FracturiaDimensions.THE_SIFT);
			if (sift == null || server.getTickCount() % SPAWN_INTERVAL != 0) {
				return;
			}
			for (ServerPlayer player : sift.players()) {
				if (!player.isSpectator() && player.isAlive()) {
					spawnNear(sift, player);
				}
			}
		});
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof ServerPlayer player) {
				leaveSouls(player);
			}
		});
	}

	private static void spawnNear(ServerLevel level, ServerPlayer player) {
		if (!level.environmentAttributes().getValue(FracturiaEnvironmentAttributes.SOULS_AWAKE, player.blockPosition())) {
			return;
		}
		AABB around = player.getBoundingBox().inflate(COUNT_RANGE);
		if (level.getEntities(FracturiaEntities.SOUL, around, WanderingSoul::isWild).size() >= MAX_NEARBY) {
			return;
		}
		RandomSource random = level.getRandom();
		for (int attempt = 0; attempt < SPAWN_ATTEMPTS; attempt++) {
			float angle = random.nextFloat() * Mth.TWO_PI;
			int distance = random.nextIntBetweenInclusive(MIN_DISTANCE, MAX_DISTANCE);
			int x = player.getBlockX() + Math.round(Mth.cos(angle) * distance);
			int z = player.getBlockZ() + Math.round(Mth.sin(angle) * distance);
			if (!level.isPositionEntityTicking(new BlockPos(x, player.getBlockY(), z))) {
				continue;
			}
			int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
			WanderingSoul soul = WanderingSoul.wild(level, new Vec3(x + 0.5, y + 1.0, z + 0.5));
			if (y > level.getMinY() && Math.abs(y - player.getY()) < COUNT_RANGE && level.noCollision(soul)) {
				level.addFreshEntity(soul);
				return;
			}
		}
	}

	/** Dans le vide, les âmes seraient perdues : le joueur les garde. */
	private static void leaveSouls(ServerPlayer player) {
		ServerLevel level = player.level();
		int souls = Souls.get(player).souls();
		if (souls == 0 || player.getY() < level.getMinY() || level.getGameRules().get(GameRules.KEEP_INVENTORY)) {
			return;
		}
		if (level.addFreshEntity(WanderingSoul.lost(player, souls))) {
			Souls.set(player, 0);
		}
	}
}
