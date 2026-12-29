package com.norako.fracturia.dimension.sift.item;

import com.norako.fracturia.registry.FracturiaAttachments;
import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * L'élan donné par la Plume du Monarch. Le joueur se déplace lui-même, à partir du départ et de la direction envoyés ici ;
 * le serveur suit son passage et tranche ce qui s'y trouve.
 *
 * @param start moment du départ, en temps de jeu
 * @param way direction, de longueur 1
 */
public record PlumeDash(long start, Vec3 way) {
	/** Durée et vitesse de l'élan : 7 blocs environ, freinage compris. */
	public static final int TICKS = 5;
	public static final double SPEED = 1.3;
	/** Vitesse qui reste à l'arrivée. */
	public static final double EXIT_SPEED = 0.2;

	public static final StreamCodec<ByteBuf, PlumeDash> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.LONG, PlumeDash::start,
		Vec3.STREAM_CODEC, PlumeDash::way,
		PlumeDash::new
	);

	private static final float DAMAGE = 8.0F;
	private static final double REACH = 0.9;
	private static final double PUSH = 0.35;
	/** On peut viser un peu vers le haut ou vers le bas, sans pouvoir s'envoler. */
	private static final double MAX_RISE = 0.3;
	private static final double MAX_DROP = -0.5;
	/** Le serveur suit le joueur un peu plus longtemps, le temps que ses derniers pas arrivent. */
	private static final int WATCHED_TICKS = TICKS + 5;

	private static final DustParticleOptions MINT = new DustParticleOptions(0x8CF0C4, 1.3F);
	private static final DustParticleOptions CYAN = new DustParticleOptions(0xA6ECF4, 0.9F);
	private static final double TRAIL_STEP = 0.2;

	/** Les élans que le serveur suit en ce moment. */
	private static final Map<UUID, Flight> FLIGHTS = new HashMap<>();

	private static final class Flight {
		private final Set<Entity> cut = new HashSet<>();
		private final ServerLevel level;
		private Vec3 last;
		private int age;

		private Flight(ServerLevel level, Vec3 from) {
			this.level = level;
			this.last = from;
		}
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (Iterator<Map.Entry<UUID, Flight>> flights = FLIGHTS.entrySet().iterator(); flights.hasNext(); ) {
				Map.Entry<UUID, Flight> entry = flights.next();
				ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
				Flight flight = entry.getValue();
				if (player == null || !player.isAlive() || player.level() != flight.level || ++flight.age > WATCHED_TICKS) {
					flights.remove();
				} else {
					follow(player, flight);
				}
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> FLIGHTS.clear());
	}

	static void start(ServerPlayer player) {
		Vec3 look = player.getLookAngle();
		Vec3 ahead = Vec3.directionFromRotation(0.0F, player.getYRot());
		Vec3 way = new Vec3(ahead.x, Mth.clamp(look.y, MAX_DROP, MAX_RISE), ahead.z).normalize();
		ServerLevel level = player.level();
		FLIGHTS.put(player.getUUID(), new Flight(level, player.position()));
		player.setAttached(FracturiaAttachments.PLUME_DASH, new PlumeDash(level.getGameTime(), way));
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TRIDENT_RIPTIDE_1, player.getSoundSource(), 0.8F, 1.5F);
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, player.getSoundSource(), 1.0F, 0.7F);
	}

	private static void follow(ServerPlayer player, Flight flight) {
		Vec3 from = flight.last;
		Vec3 step = player.position().subtract(from);
		flight.last = player.position();
		player.resetFallDistance();
		if (step.length() < EXIT_SPEED) {
			return;
		}
		trail(flight.level, player, from, step);
		AABB path = player.getBoundingBox().expandTowards(step.scale(-1.0)).inflate(REACH, 0.3, REACH);
		for (LivingEntity victim : flight.level.getEntitiesOfClass(LivingEntity.class, path, entity -> canCut(player, entity))) {
			if (flight.cut.add(victim)) {
				cut(flight.level, player, victim, step.normalize());
			}
		}
	}

	private static void cut(ServerLevel level, ServerPlayer player, LivingEntity victim, Vec3 way) {
		if (victim.hurtServer(level, level.damageSources().playerAttack(player), DAMAGE)) {
			victim.push(way.x * PUSH, 0.2, way.z * PUSH);
			level.sendParticles(ParticleTypes.SWEEP_ATTACK, victim.getX(), victim.getY(0.6), victim.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
			level.playSound(null, victim.getX(), victim.getY(), victim.getZ(), SoundEvents.PLAYER_ATTACK_CRIT, player.getSoundSource(), 1.0F, 0.8F);
		}
	}

	private static boolean canCut(ServerPlayer player, LivingEntity victim) {
		if (victim == player || !victim.isAlive() || victim instanceof ArmorStand || victim.isAlliedTo(player) || player.isPassengerOfSameVehicle(victim)) {
			return false;
		}
		if (victim instanceof OwnableEntity pet && pet.getOwner() == player) {
			return false;
		}
		return !(victim instanceof Player other) || player.canHarmPlayer(other);
	}

	/** Trois traits de lumière, comme des barbes de plume : menthe sur les côtés, cyan au milieu. */
	private static void trail(ServerLevel level, ServerPlayer player, Vec3 from, Vec3 step) {
		Vec3 side = new Vec3(-step.z, 0.0, step.x).normalize().scale(0.45);
		int points = Mth.ceil(step.length() / TRAIL_STEP);
		for (int i = 0; i < points; i++) {
			Vec3 at = from.add(step.scale((double) i / points)).add(0.0, player.getBbHeight() * 0.5, 0.0);
			level.sendParticles(CYAN, at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
			level.sendParticles(MINT, at.x + side.x, at.y + 0.35, at.z + side.z, 1, 0.0, 0.0, 0.0, 0.0);
			level.sendParticles(MINT, at.x - side.x, at.y - 0.35, at.z - side.z, 1, 0.0, 0.0, 0.0, 0.0);
		}
		level.sendParticles(ParticleTypes.SCULK_SOUL, player.getX(), player.getY(0.4), player.getZ(), 1, 0.2, 0.2, 0.2, 0.01);
	}
}
