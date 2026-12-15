package com.norako.fracturia.progression;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import com.norako.fracturia.lore.CelestialExecutor;
import org.junit.jupiter.api.Test;

class PlayerProgressTest {
	@Test
	void unNouveauJoueurNAVaincuPersonne() {
		assertTrue(PlayerProgress.EMPTY.defeatedExecutors().isEmpty());
	}

	@Test
	void vaincreUnExecuteurLAjouteSansModifierLAncienneProgression() {
		PlayerProgress before = PlayerProgress.EMPTY;
		PlayerProgress after = before.withDefeated(CelestialExecutor.ARKONIE);
		assertTrue(after.hasDefeated(CelestialExecutor.ARKONIE));
		assertFalse(before.hasDefeated(CelestialExecutor.ARKONIE));
	}

	@Test
	void laProgressionSeSauvegardeEtSeRecharge() {
		PlayerProgress progress = PlayerProgress.EMPTY
			.withDefeated(CelestialExecutor.ARKONIE)
			.withDefeated(CelestialExecutor.BIRUNE);
		var saved = PlayerProgress.CODEC.encodeStart(JsonOps.INSTANCE, progress).getOrThrow();
		assertEquals(progress, PlayerProgress.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow());
	}
}
