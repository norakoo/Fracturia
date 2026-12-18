package com.norako.fracturia.progression;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.norako.fracturia.lore.CelestialExecutor;
import net.minecraft.resources.Identifier;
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

	@Test
	void vaincreUnExecuteurLeRendAussiDecouvert() {
		PlayerProgress progress = PlayerProgress.EMPTY.withDefeated(CelestialExecutor.ARKONIE);
		assertTrue(progress.hasDiscovered(CelestialExecutor.ARKONIE));
		assertFalse(progress.hasDiscovered(CelestialExecutor.BIRUNE));
	}

	@Test
	void lesDimensionsVisiteesSontRetenues() {
		Identifier arkonia = Identifier.fromNamespaceAndPath("fracturia", "arkonia");
		PlayerProgress progress = PlayerProgress.EMPTY.withVisited(arkonia);
		assertTrue(progress.hasVisited(arkonia));
		assertFalse(PlayerProgress.EMPTY.hasVisited(arkonia));
	}

	@Test
	void uneAncienneSauvegardeSansLesNouveauxChampsSeCharge() {
		var json = JsonParser.parseString("{\"defeated_executors\":[\"arkonie\"]}");
		PlayerProgress progress = PlayerProgress.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
		assertTrue(progress.hasDefeated(CelestialExecutor.ARKONIE));
		assertTrue(progress.visitedDimensions().isEmpty());
	}

	@Test
	void toutSeSauvegardeEtSeRecharge() {
		PlayerProgress progress = PlayerProgress.EMPTY
			.withDiscovered(CelestialExecutor.XYLO)
			.withVisited(Identifier.fromNamespaceAndPath("minecraft", "the_nether"));
		var saved = PlayerProgress.CODEC.encodeStart(JsonOps.INSTANCE, progress).getOrThrow();
		assertEquals(progress, PlayerProgress.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow());
	}
}
