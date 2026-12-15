package com.norako.fracturia.entity.boss;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class BossPhasesTest {
	private static final float[] TROIS_PHASES = {0.66f, 0.33f};

	@Test
	void sansSeuilLeBossNAQuUnePhase() {
		assertEquals(0, BossPhases.phaseFor(0.1f, new float[0]));
	}

	@Test
	void leBossCommenceEnPhaseZero() {
		assertEquals(0, BossPhases.phaseFor(1.0f, TROIS_PHASES));
		assertEquals(0, BossPhases.phaseFor(0.7f, TROIS_PHASES));
	}

	@Test
	void chaqueSeuilFranchiAjouteUnePhase() {
		assertEquals(1, BossPhases.phaseFor(0.66f, TROIS_PHASES));
		assertEquals(1, BossPhases.phaseFor(0.5f, TROIS_PHASES));
		assertEquals(2, BossPhases.phaseFor(0.2f, TROIS_PHASES));
		assertEquals(2, BossPhases.phaseFor(0.0f, TROIS_PHASES));
	}
}
