package com.norako.fracturia.dimension.end.entity.enderman;

import com.norako.fracturia.corruption.Corruption;
import com.norako.fracturia.registry.FracturiaSounds;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Les sons de chaque mouvement de l'Enderman, calés sur ses animations : les siens, changés de hauteur et superposés.
 * Les instants sont en ticks depuis le début du mouvement. Ceux de ses pas et de son repos sont joués par le client.
 */
public final class EndermanSounds {
	private static final float CORRUPTED_PITCH = 0.7F;

	private static final Map<EndermanMove, Track> MOVES = new EnumMap<>(EndermanMove.class);

	private static final Track TELEPORT = new Track()
		.add(2, FracturiaSounds.ENDERMAN_SNAP, 0.45F, 1.7F)
		.add(2, FracturiaSounds.ENDERMAN_RUSH, 0.8F, 1.7F)
		.add(5, FracturiaSounds.ENDERMAN_SNAP, 0.9F, 0.9F);

	private static final Track HURT = new Track().snap(3, 0.3F).snap(5, 0.3F);

	/** Son cri de mort est joué par le jeu. Il crie encore en quittant le sol, puis se referme en un fil. */
	private static final Track DEATH = new Track()
		.snap(14, 0.3F).snap(18, 0.3F)
		.add(20, FracturiaSounds.ENDERMAN_SCREAM_2, 0.75F, 0.75F)
		.add(23, FracturiaSounds.ENDERMAN_SCREAM_4, 0.6F, 0.6F)
		.add(42, FracturiaSounds.ENDERMAN_RUSH, 0.9F, 0.55F)
		.add(53, FracturiaSounds.ENDERMAN_SNAP, 1.0F, 0.6F);

	static {
		MOVES.put(EndermanMove.RAGE, new Track()
			.add(0, SoundEvents.ENDERMAN_AMBIENT, 1.0F, 0.5F)
			.snap(8, 0.3F)
			.add(18, SoundEvents.ENDERMAN_AMBIENT, 0.9F, 0.6F)
			.snap(19, 0.3F).snap(22, 0.3F).snap(27, 0.3F).snap(30, 0.3F)
			// Au-dessus de 1, un son n'est pas plus fort : il porte plus loin.
			.add(34, FracturiaSounds.ENDERMAN_SCREAM_1, 3.0F, 0.65F)
			.add(34, FracturiaSounds.ENDERMAN_SCREAM_3, 0.7F, 0.55F)
			.snap(60, 0.25F).snap(64, 0.25F));
		MOVES.put(EndermanMove.CLAW_RIGHT, claw());
		MOVES.put(EndermanMove.CLAW_LEFT, claw());
		MOVES.put(EndermanMove.GRAB, new Track()
			.add(0, FracturiaSounds.ENDERMAN_SNAP, 0.5F, 1.5F)
			.snap(5, 0.25F)
			.snap(39, 0.2F)
			.add(49, SoundEvents.ENDERMAN_AMBIENT, 0.4F, 0.7F));
		MOVES.put(EndermanMove.PLACE, new Track()
			.snap(0, 0.3F)
			.add(10, FracturiaSounds.ENDERMAN_SNAP, 0.35F, 1.6F)
			.snap(26, 0.22F).snap(37, 0.22F)
			.add(43, SoundEvents.ENDERMAN_AMBIENT, 0.45F, 0.7F));
	}

	private EndermanSounds() {
	}

	/** Un cri bref, et le bras qui fend l'air. */
	private static Track claw() {
		return new Track()
			.add(1, FracturiaSounds.ENDERMAN_SNAP, 0.4F, 1.8F)
			.add(2, SoundEvents.ENDERMAN_HURT, 0.5F, 1.3F)
			.add(3, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 0.75F)
			.snap(10, 0.2F);
	}

	/** Appelé à chaque tick côté serveur. {@code sinceHurt} : ticks écoulés depuis le dernier coup reçu. */
	static void tick(Enderman enderman, long sinceHurt) {
		if (enderman.isDeadOrDying()) {
			DEATH.play(enderman, enderman.deathTime);
			return;
		}
		HURT.play(enderman, sinceHurt);
		EndermanTeleport teleport = EndermanTeleport.of(enderman);
		if (teleport != null) {
			TELEPORT.play(enderman, enderman.level().getGameTime() - teleport.time());
		}
		EndermanAction action = EndermanAction.of(enderman);
		if (action != null) {
			MOVES.get(action.move()).play(enderman, action.elapsed(enderman));
		}
	}

	/** Il disparaît : on l'entend là où il était. La suite vient de l'endroit où il arrive. */
	public static void vanish(Enderman enderman, Vec3 from) {
		if (!enderman.isSilent()) {
			enderman.level().playSound(null, from.x, from.y, from.z, FracturiaSounds.ENDERMAN_SNAP, enderman.getSoundSource(), 0.45F, pitch(enderman, 2.0F));
		}
	}

	/** Sa griffe a touché. */
	static void strike(Enderman enderman) {
		play(enderman, SoundEvents.PLAYER_ATTACK_STRONG, 1.0F, 0.8F);
	}

	/** Le bloc s'arrache du sol, avec le bruit de sa matière. */
	static void tearOut(Enderman enderman, BlockState state) {
		SoundType type = state.getSoundType();
		play(enderman, type.getBreakSound(), 1.0F, 0.6F);
		play(enderman, SoundEvents.GRAVEL_BREAK, 1.0F, 0.55F);
		play(enderman, SoundEvents.ENDERMAN_HURT, 0.35F, 0.5F);
	}

	/** Le bloc touche le sol. */
	static void setDown(Enderman enderman, BlockState state) {
		play(enderman, state.getSoundType().getPlaceSound(), 1.0F, 0.5F);
		play(enderman, SoundEvents.GRAVEL_BREAK, 1.0F, 0.5F);
		play(enderman, SoundEvents.PLAYER_ATTACK_STRONG, 0.75F, 0.5F);
	}

	private static void play(Enderman enderman, SoundEvent sound, float volume, float pitch) {
		enderman.playSound(sound, volume, pitch(enderman, pitch));
	}

	/** Corrompu, il a la voix plus grave. */
	public static float pitch(Enderman enderman, float pitch) {
		return Corruption.isCorrupted(enderman) ? pitch * CORRUPTED_PITCH : pitch;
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

		/** Une saccade : sa téléportation, très courte. */
		private Track snap(int tick, float volume) {
			return add(tick, FracturiaSounds.ENDERMAN_SNAP, volume, 1.7F + tick % 4 * 0.1F);
		}

		private void play(Enderman enderman, long elapsed) {
			for (Cue cue : cues) {
				if (cue.tick == elapsed) {
					EndermanSounds.play(enderman, cue.sound, cue.volume, cue.pitch);
				}
			}
		}
	}
}
