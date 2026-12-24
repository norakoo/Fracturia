package com.norako.fracturia.dimension.sift.entity.warden;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.warden.Warden;
import org.jspecify.annotations.Nullable;

/**
 * Les sons de chaque mouvement du Warden, calés sur ses animations. Les instants sont en ticks depuis le début
 * du mouvement (20 ticks = 1 seconde). Un son qui monte lentement part en avance, pour être au plus fort au bon moment.
 */
public final class WardenSounds {
	private static final Map<WardenMove, Track> MOVES = new EnumMap<>(WardenMove.class);
	private static final Map<Pose, Track> POSES = new EnumMap<>(Pose.class);
	private static final Track DEATH = new Track();

	static {
		MOVES.put(WardenMove.STRIKE_RIGHT, new Track().whoosh(7, 0.55F));
		MOVES.put(WardenMove.STRIKE_LEFT, new Track().whoosh(7, 0.6F));
		MOVES.put(WardenMove.SWEEP, new Track()
			.add(4, SoundEvents.WARDEN_LISTENING_ANGRY, 3.0F, 0.8F)
			.whoosh(8, 0.5F).whoosh(18, 0.55F)
			.feet(10, 20, 30));
		MOVES.put(WardenMove.SLAM, new Track()
			.add(2, SoundEvents.WARDEN_AGITATED, 4.0F, 1.1F)
			.whoosh(17, 0.45F)
			.add(19, SoundEvents.MACE_SMASH_GROUND_HEAVY, 3.0F, 0.6F)
			.dirt(19)
			.feet(39, 41));
		MOVES.put(WardenMove.SCREAM, new Track()
			.add(1, SoundEvents.WARDEN_SNIFF, 2.0F, 0.8F)
			.add(8, SoundEvents.WARDEN_ROAR, 3.0F, 1.0F)
			.add(8, SoundEvents.SCULK_SHRIEKER_SHRIEK, 2.0F, 0.7F)
			.feet(16, 50));
		// Le jeu joue déjà la charge et le tir : on ajoute la cage thoracique qui s'ouvre et le cœur qui s'emballe.
		MOVES.put(WardenMove.SONIC_BOOM, new Track()
			.add(5, SoundEvents.BONE_BLOCK_BREAK, 1.5F, 0.6F)
			.add(16, SoundEvents.BONE_BLOCK_BREAK, 1.5F, 0.7F)
			.add(26, SoundEvents.BONE_BLOCK_BREAK, 1.5F, 0.8F)
			.heart(6, 1.0F).heart(14, 1.1F).heart(21, 1.2F).heart(26, 1.3F).heart(29, 1.4F).heart(32, 1.5F)
			.add(54, SoundEvents.BONE_BLOCK_PLACE, 1.5F, 0.6F)
			.feet(7, 12, 51, 57));
		MOVES.put(WardenMove.STUN, new Track()
			.add(4, SoundEvents.WARDEN_HURT, 5.0F, 0.5F)
			.feet(9, 12)
			.thud(17, 2.0F)
			.heart(30, 0.7F).heart(55, 0.7F).heart(80, 0.7F)
			.add(38, SoundEvents.WARDEN_AMBIENT, 3.0F, 0.7F)
			.add(98, SoundEvents.WARDEN_AGITATED, 4.0F, 0.8F)
			.feet(113, 118));
		MOVES.put(WardenMove.BURROW, dive().add(1, SoundEvents.WARDEN_DIG, 5.0F, 1.0F));
		MOVES.put(WardenMove.SURFACE, new Track()
			.feet(1, 5, 9)
			.dirt(2, 6, 10)
			.add(5, SoundEvents.WARDEN_ANGRY, 5.0F, 0.8F)
			.thud(12, 3.0F)
			.dirt(12)
			.thud(23, 2.0F)
			.feet(39, 41));

		POSES.put(Pose.ROARING, new Track()
			.add(4, SoundEvents.WARDEN_SNIFF, 2.0F, 0.7F)
			.add(24, SoundEvents.SCULK_SHRIEKER_SHRIEK, 2.0F, 0.7F)
			.feet(32));
		// À gauche, à droite, puis longuement en l'air.
		POSES.put(Pose.SNIFFING, new Track()
			.add(11, SoundEvents.WARDEN_SNIFF, 5.0F, 1.2F)
			.add(37, SoundEvents.WARDEN_SNIFF, 5.0F, 1.25F)
			.add(60, SoundEvents.WARDEN_SNIFF, 5.0F, 0.9F));
		POSES.put(Pose.DIGGING, dive());
		// Une main, l'autre, puis le corps qui s'arrache au sol.
		POSES.put(Pose.EMERGING, new Track().thud(26, 1.5F).thud(38, 1.5F).dirt(26, 38, 64).thud(64, 2.0F).feet(92));

		int[] beats = {1, 8, 14, 20, 24, 28, 30, 33, 35};
		for (int i = 0; i < beats.length; i++) {
			DEATH.heart(beats[i], 1.0F + 0.07F * i);
		}
		DEATH.feet(6, 10)
			.add(34, SoundEvents.BONE_BLOCK_BREAK, 2.0F, 0.5F)
			.thud(WardenDeath.FALL, 3.0F)
			// Se fait entendre 0,7 s après son départ, quand le corps commence à s'enfoncer.
			.add(WardenDeath.SINK - 14, SoundEvents.WARDEN_DIG, 2.0F, 1.2F);
	}

	private WardenSounds() {
	}

	/** Appelé à chaque tick côté serveur. */
	public static void tick(Warden warden, int poseTicks) {
		WardenAction action = WardenAction.of(warden);
		if (warden.isDeadOrDying()) {
			DEATH.play(warden, warden.deathTime);
		} else if (action != null) {
			play(MOVES.get(action.move()), warden, action.elapsed(warden));
		} else {
			play(POSES.get(warden.getPose()), warden, poseTicks);
		}
	}

	/** Un pas : celui du jeu, et le poids de la bête. */
	public static void step(Warden warden) {
		warden.level().playLocalSound(warden, SoundEvents.WARDEN_STEP, warden.getSoundSource(), 10.0F, 1.0F);
		warden.level().playLocalSound(warden, SoundEvents.RAVAGER_STEP, warden.getSoundSource(), 0.35F, 0.6F);
	}

	private static void play(@Nullable Track track, Warden warden, int elapsed) {
		if (track != null) {
			track.play(warden, elapsed);
		}
	}

	/** Les coups de griffe dans la terre, puis le plongeon. */
	private static Track dive() {
		return new Track().dirt(16, 21, 26, 32, 37, 42, 46).thud(62, 2.0F).dirt(62);
	}

	private record Cue(int tick, SoundEvent sound, float volume, float pitch) {
	}

	/** Les sons d'un mouvement. */
	private static final class Track {
		private final List<Cue> cues = new ArrayList<>();

		private Track add(int tick, SoundEvent sound, float volume, float pitch) {
			cues.add(new Cue(tick, sound, volume, pitch));
			return this;
		}

		/** Un bras fend l'air. */
		private Track whoosh(int tick, float pitch) {
			return add(tick, SoundEvents.PLAYER_ATTACK_SWEEP, 2.0F, pitch);
		}

		/** Un choc lourd sur le sol. */
		private Track thud(int tick, float volume) {
			return add(tick, SoundEvents.RAVAGER_STEP, volume, 0.5F).add(tick, SoundEvents.MACE_SMASH_GROUND, volume, 0.5F);
		}

		private Track heart(int tick, float pitch) {
			return add(tick, SoundEvents.WARDEN_HEARTBEAT, 5.0F, pitch);
		}

		private Track feet(int... ticks) {
			for (int tick : ticks) {
				add(tick, SoundEvents.RAVAGER_STEP, 0.5F, 0.6F);
			}
			return this;
		}

		private Track dirt(int... ticks) {
			for (int tick : ticks) {
				add(tick, SoundEvents.ROOTED_DIRT_BREAK, 3.0F, 0.6F);
			}
			return this;
		}

		private void play(Warden warden, int elapsed) {
			for (Cue cue : cues) {
				if (cue.tick == elapsed) {
					warden.playSound(cue.sound, cue.volume, cue.pitch);
				}
			}
		}
	}
}
