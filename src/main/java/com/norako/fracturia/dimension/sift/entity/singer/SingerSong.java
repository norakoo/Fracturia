package com.norako.fracturia.dimension.sift.entity.singer;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

import java.util.Map;

/** La chanson du Singer : deux longues phrases, comme dans son animation. */
final class SingerSong {
	/** Hauteur de chaque note, en demi-tons, selon le moment où elle commence. */
	private static final Map<Integer, Integer> NOTES = Map.ofEntries(
		Map.entry(25, 6), Map.entry(33, 9), Map.entry(41, 13), Map.entry(51, 11),
		Map.entry(70, 9), Map.entry(76, 13), Map.entry(82, 16), Map.entry(90, 18), Map.entry(102, 16));
	/** Demi-tons entre la note la plus grave d'un bloc musical et la normale, et nombre de couleurs des notes. */
	private static final double MIDDLE = 12.0;
	private static final double COLORS = 24.0;

	private SingerSong() {
	}

	static void tick(ServerLevel level, Singer singer, int time) {
		Integer note = NOTES.get(time);
		if (note == null) {
			return;
		}
		float pitch = (float) Math.pow(2.0, (note - MIDDLE) / MIDDLE);
		singer.playSound(SoundEvents.NOTE_BLOCK_FLUTE.value(), 1.5F, pitch);
		singer.playSound(SoundEvents.NOTE_BLOCK_CHIME.value(), 0.5F, pitch);
		Vec3 mouth = singer.mouth();
		// Avec zéro particule demandée, le premier écart donne sa couleur à la note
		level.sendParticles(ParticleTypes.NOTE, mouth.x, mouth.y + 0.7, mouth.z, 0, note / COLORS, 0.0, 0.0, 1.0);
	}
}
