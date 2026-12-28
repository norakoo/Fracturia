package com.norako.fracturia.dimension.sift.spawn;

import com.norako.fracturia.dimension.sift.entity.monarch.Monarch;
import com.norako.fracturia.dimension.sift.structure.NestStructure;
import com.norako.fracturia.network.payload.MonarchArrivalPayload;
import com.norako.fracturia.registry.FracturiaDimensions;
import com.norako.fracturia.registry.FracturiaEntities;
import com.norako.fracturia.registry.FracturiaTags;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Fait tomber le Monarch. Chaque Sculker nest a le sien, qui arrive quand un joueur s'avance dans l'arène. Une fois qu'un Monarch
 * a été vaincu, d'autres peuvent aussi tomber n'importe où dans le Sift, très rarement, et tout le monde en est averti.
 */
public final class MonarchSpawner {
	private static final int NEST_INTERVAL = 20;
	/** Le Monarch tombe quand un joueur est à cette distance du milieu du nid. */
	private static final double NEST_RANGE = 20.0;
	private static final double NEST_HEIGHT = 10.0;

	/** Une chance par minute et par joueur : environ une toutes les deux heures. */
	private static final int WILD_INTERVAL = 1200;
	private static final float WILD_CHANCE = 0.008F;
	private static final int ATTEMPTS = 40;
	private static final int MIN_DISTANCE = 14;
	private static final int MAX_DISTANCE = 26;
	/** On cherche un sol à moins de cette différence de hauteur avec le joueur. */
	private static final int CLIMB = 10;
	/** Place libre qu'il lui faut autour de lui, en blocs. */
	private static final double ROOM = 1.5;

	private MonarchSpawner() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			ServerLevel sift = server.getLevel(FracturiaDimensions.THE_SIFT);
			if (sift == null || sift.getDifficulty() == Difficulty.PEACEFUL) {
				return;
			}
			int now = server.getTickCount();
			if (now % NEST_INTERVAL == 0) {
				sift.players().stream().filter(MonarchSpawner::isFighter).forEach(player -> wakeNest(sift, player));
			}
			if (now % WILD_INTERVAL == WILD_INTERVAL / 4 && MonarchReign.get(sift).isBeaten()
					&& sift.getGameRules().get(GameRules.SPAWN_MOBS) && sift.getGameRules().get(GameRules.SPAWN_MONSTERS)) {
				for (ServerPlayer player : sift.players()) {
					if (isFighter(player) && sift.getRandom().nextFloat() < WILD_CHANCE) {
						spawnNear(sift, player);
					}
				}
			}
		});
	}

	private static boolean isFighter(ServerPlayer player) {
		return player.isAlive() && !player.isSpectator() && !player.isCreative();
	}

	private static boolean isAlreadyThere(ServerLevel level) {
		return !level.getEntities(FracturiaEntities.MONARCH, Monarch::isAlive).isEmpty();
	}

	private static void wakeNest(ServerLevel level, ServerPlayer player) {
		BlockPos nest = NestStructure.find(level.structureManager(), player.blockPosition());
		if (nest == null || Math.abs(player.getY() - nest.getY()) > NEST_HEIGHT || Vec3.atCenterOf(nest).vectorTo(player.position()).horizontalDistance() > NEST_RANGE) {
			return;
		}
		// Tant que les créatures de l'arène ne sont pas chargées, son Monarch y est peut-être déjà
		if (!level.areEntitiesLoaded(ChunkPos.containing(nest).pack()) || MonarchReign.get(level).isEmpty(nest) || isAlreadyThere(level)) {
			return;
		}
		drop(level, nest, player, nest);
	}

	/** Vrai s'il a trouvé une place. */
	public static boolean spawnNear(ServerLevel level, ServerPlayer player) {
		if (isAlreadyThere(level)) {
			return false;
		}
		RandomSource random = level.getRandom();
		for (int attempt = 0; attempt < ATTEMPTS; attempt++) {
			float angle = random.nextFloat() * Mth.TWO_PI;
			int distance = random.nextIntBetweenInclusive(MIN_DISTANCE, MAX_DISTANCE);
			BlockPos start = player.blockPosition().offset(Math.round(Mth.cos(angle) * distance), CLIMB, Math.round(Mth.sin(angle) * distance));
			if (!level.isPositionEntityTicking(start)) {
				continue;
			}
			for (int down = 0; down <= 2 * CLIMB; down++) {
				BlockPos pos = start.below(down);
				if (isGround(level.getBlockState(pos.below())) && !BossArena.isReserved(level, pos) && hasRoom(level, pos) && drop(level, pos, player, null)) {
					MonarchArrivalPayload news = new MonarchArrivalPayload(pos);
					level.getServer().getPlayerList().getPlayers().forEach(reader -> ServerPlayNetworking.send(reader, news));
					return true;
				}
			}
		}
		return false;
	}

	private static boolean isGround(BlockState state) {
		return state.is(FracturiaTags.SIFT_GROUND) || state.is(FracturiaTags.SCULK_SPREADS_ON);
	}

	private static boolean hasRoom(ServerLevel level, BlockPos pos) {
		return level.noCollision(FracturiaEntities.MONARCH.getDimensions().makeBoundingBox(Vec3.atBottomCenterOf(pos)).inflate(ROOM, 0.0, ROOM).move(0.0, 0.1, 0.0))
			&& level.getFluidState(pos).isEmpty();
	}

	private static boolean drop(ServerLevel level, BlockPos pos, ServerPlayer player, @Nullable BlockPos nest) {
		Monarch monarch = FracturiaEntities.MONARCH.create(level, EntitySpawnReason.EVENT);
		if (monarch == null) {
			return false;
		}
		float yaw = (float) (Mth.atan2(player.getZ() - pos.getZ(), player.getX() - pos.getX()) * Mth.RAD_TO_DEG) - 90.0F;
		monarch.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yaw, 0.0F);
		monarch.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.EVENT, null);
		if (nest != null) {
			monarch.settle(nest);
		}
		return level.addFreshEntity(monarch);
	}
}
