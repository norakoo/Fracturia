package com.norako.fracturia.dimension.sift.soul;

import com.norako.fracturia.corruption.Corruption;
import com.norako.fracturia.dimension.sift.entity.SiftCreature;
import com.norako.fracturia.dimension.sift.entity.soul.WanderingSoul;
import com.norako.fracturia.dimension.sift.item.SiftiteEquipment;
import com.norako.fracturia.dimension.sift.tide.SiftTide;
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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Fait apparaître les âmes sauvages pendant l'Endurance, libère celles des mobs tués dans le Sift,
 * et laisse sur place celles d'un joueur qui meurt.
 */
public final class SoulEvents {
	private static final int SPAWN_INTERVAL = 20;
	private static final int SPAWN_ATTEMPTS = 4;
	/** Nombre d'âmes sauvages autour d'un joueur, au plus. */
	private static final int MAX_NEARBY = 30;
	private static final double COUNT_RANGE = 48.0;
	private static final int MIN_DISTANCE = 8;
	private static final int MAX_DISTANCE = 32;
	/** Les âmes sauvages apparaissent par petits groupes. */
	private static final int MAX_GROUP = 3;
	private static final double GROUP_SPREAD = 3.0;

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
			} else if (entity instanceof Mob mob && mob.level() instanceof ServerLevel level) {
				release(level, mob, soulsOf(level, mob));
				reap(level, mob, source);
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
			double x = player.getX() + Mth.cos(angle) * distance;
			double z = player.getZ() + Mth.sin(angle) * distance;
			if (spawnSoul(level, player, x, z)) {
				for (int extra = random.nextInt(MAX_GROUP); extra > 0; extra--) {
					spawnSoul(level, player, x + random.triangle(0.0, GROUP_SPREAD), z + random.triangle(0.0, GROUP_SPREAD));
				}
				return;
			}
		}
	}

	private static boolean spawnSoul(ServerLevel level, ServerPlayer player, double x, double z) {
		if (!level.isPositionEntityTicking(BlockPos.containing(x, player.getY(), z))) {
			return false;
		}
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
		WanderingSoul soul = WanderingSoul.wild(level, new Vec3(x, y + 1.0, z));
		return y > level.getMinY() && Math.abs(y - player.getY()) < COUNT_RANGE && level.noCollision(soul) && level.addFreshEntity(soul);
	}

	/** Dans le Sift, une créature morte libère des âmes, plus ou moins selon la marée. */
	public static void release(ServerLevel level, Mob mob, int amount) {
		if (amount <= 0 || level.dimension() != FracturiaDimensions.THE_SIFT) {
			return;
		}
		float souls = amount * SiftTide.current(level).soulMultiplier();
		// Une demi-âme devient une âme une fois sur deux.
		int released = Mth.floor(souls + level.getRandom().nextFloat());
		if (released > 0) {
			level.addFreshEntity(WanderingSoul.released(level, mob, released));
		}
	}

	/** Une arme en Siftite arrache une âme de plus à chaque créature, quelle que soit la marée. */
	private static void reap(ServerLevel level, Mob mob, DamageSource source) {
		ItemStack weapon = source.getWeaponItem();
		if (level.dimension() == FracturiaDimensions.THE_SIFT && source.getEntity() instanceof ServerPlayer
			&& weapon != null && weapon.is(SiftiteEquipment.SOUL_REAPERS)) {
			level.addFreshEntity(WanderingSoul.released(level, mob, SiftiteEquipment.REAPED_SOULS));
		}
	}

	private static int soulsOf(ServerLevel level, Mob mob) {
		if (mob instanceof SiftCreature creature) {
			return creature.souls();
		}
		if (!Corruption.isCorrupted(mob)) {
			return 0;
		}
		return Corruption.variantOf(level, mob.getType()).map(variant -> variant.sift().souls()).orElse(0);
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
