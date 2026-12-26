package com.norako.fracturia.client.dimension.end.entity.enderman;

import com.norako.fracturia.dimension.end.entity.enderman.EndermanSounds;
import com.norako.fracturia.registry.FracturiaSounds;
import net.minecraft.world.entity.monster.Enderman;
import org.jspecify.annotations.Nullable;

/** Le claquement discret de ses saccades quand il attend ou se déplace, joué à l'image même où il saute. */
final class EndermanSnaps {
	private EndermanSnaps() {
	}

	/** Ne joue rien si le mouvement vient de changer : le geste qui commence a ses propres sons. */
	static void play(Enderman enderman, @Nullable Object lastClip, long lastJump, Object clip, long jump) {
		float volume = clip.equals(lastClip) && jump != lastJump ? volume(clip, lastJump, jump) : 0;
		if (volume > 0 && !enderman.isSilent()) {
			float pitch = 1.7F + enderman.getRandom().nextFloat() * 0.3F;
			enderman.level().playLocalSound(enderman, FracturiaSounds.ENDERMAN_SNAP, enderman.getSoundSource(), volume, EndermanSounds.pitch(enderman, pitch));
		}
	}

	/** Seulement quelques sauts de chaque mouvement : tous, ce serait un bruit de fond. */
	private static float volume(Object clip, long before, long now) {
		int blink = JerkyMotion.blinkOf(now);
		if (blink >= 0) {
			return clip == EndermanMotions.CALM && (blink == 0 || blink == 2) ? 0.12F : 0;
		}
		int beat = JerkyMotion.beatOf(now);
		if (beat == JerkyMotion.beatOf(before)) {
			return 0;
		}
		if (clip == EndermanMotions.CALM) {
			return beat == 1 || beat == 3 || beat == 8 || beat == 10 ? 0.22F : 0;
		}
		boolean moves = clip == EndermanMotions.WALK || clip == EndermanMotions.CARRY || clip == EndermanMotions.RUN;
		return moves && beat % 2 == 0 ? 0.16F : 0;
	}
}
