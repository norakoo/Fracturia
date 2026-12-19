package com.norako.fracturia.lore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/**
 * Garde-fous : ces tests échouent si le code s'écarte du canon officiel de Fracturia.
 */
class LoreCanonTest {
	@Test
	void ilExisteExactementNeufExecuteurs() {
		assertEquals(9, CelestialExecutor.values().length);
		assertEquals(CelestialExecutor.COUNT, CelestialExecutor.values().length);
	}

	@Test
	void lesRangsVontDeUnANeufSansDoublon() {
		Set<Integer> ranks = Arrays.stream(CelestialExecutor.values()).map(CelestialExecutor::rank).collect(Collectors.toSet());
		assertEquals(Set.of(1, 2, 3, 4, 5, 6, 7, 8, 9), ranks);
	}

	@Test
	void lesVersionsSuiventLOrdreInverseDeLaPuissance() {
		assertEquals(1, CelestialExecutor.ARKONIE.majorVersion());
		assertEquals(2, CelestialExecutor.BIRUNE.majorVersion());
		assertEquals(4, CelestialExecutor.IRIDIR.majorVersion());
		assertEquals(8, CelestialExecutor.ZYPHARE.majorVersion());
		assertEquals(9, CelestialExecutor.XYLO.majorVersion());
	}

	@Test
	void xyloACreeTousLesExecuteurs() {
		for (CelestialExecutor executor : CelestialExecutor.values()) {
			assertEquals(CelestialExecutor.XYLO, executor.creator());
		}
	}

	@Test
	void createursDeDimensionsConnus() {
		assertEquals(CelestialExecutor.VELIE, FracturiaDimension.VELIA.creator().orElseThrow());
		assertEquals(CelestialExecutor.XYLO, FracturiaDimension.ZYPHIA.creator().orElseThrow());
		assertEquals(CelestialExecutor.ZYPHARE, FracturiaDimension.ZYPHIA.associatedExecutor().orElseThrow());
	}

	@Test
	void lesCreateursNonDocumentesRestentVides() {
		assertTrue(FracturiaDimension.ARKONIA.creator().isEmpty());
		assertTrue(FracturiaDimension.IRIDIA.creator().isEmpty());
		assertTrue(FracturiaDimension.STELLARIA.creator().isEmpty());
		assertTrue(FracturiaDimension.THE_SIFT.creator().isEmpty());
	}

	@Test
	void uneDimensionNePorteJamaisLeNomDUnExecuteur() {
		for (FracturiaDimension dimension : FracturiaDimension.values()) {
			for (CelestialExecutor executor : CelestialExecutor.values()) {
				assertNotEquals(executor.id(), dimension.id());
			}
		}
	}

	@Test
	void chaqueExecuteurALaSienneEtUneSeule() {
		Set<CelestialExecutor> linked = Arrays.stream(FracturiaDimension.values())
			.filter(FracturiaDimension::isCelestial)
			.map(dimension -> dimension.associatedExecutor().orElseThrow())
			.collect(Collectors.toSet());
		assertEquals(9, Arrays.stream(FracturiaDimension.values()).filter(FracturiaDimension::isCelestial).count());
		assertEquals(Set.of(CelestialExecutor.values()), linked);
		assertFalse(FracturiaDimension.THE_SIFT.isCelestial());
	}

	@Test
	void uneDimensionCelesteArriveAvecLaVersionDeSonExecuteur() {
		for (FracturiaDimension dimension : FracturiaDimension.values()) {
			dimension.associatedExecutor().ifPresent(executor -> assertEquals(executor.majorVersion(), dimension.introducedIn()));
		}
	}

	@Test
	void laVersionUnContientLeSiftEtArkonia() {
		assertEquals(1, FracturiaDimension.THE_SIFT.introducedIn());
		assertEquals(1, FracturiaDimension.ARKONIA.introducedIn());
		assertEquals(CelestialExecutor.ARKONIE.majorVersion(), FracturiaDimension.ARKONIA.introducedIn());
	}
}
