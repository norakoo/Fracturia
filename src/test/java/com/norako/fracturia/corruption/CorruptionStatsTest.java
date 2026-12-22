package com.norako.fracturia.corruption;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

class CorruptionStatsTest {
	private static DataResult<CorruptionStats> parse(String json) {
		return CorruptionStats.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json));
	}

	@Test
	void missingValuesAreDoubled() {
		assertEquals(CorruptionStats.DOUBLED, parse("{}").getOrThrow());
		assertEquals(new CorruptionStats(3.0, 2.0, 2.0, 2.0), parse("{\"health\": 3}").getOrThrow());
	}

	@Test
	void invalidMultiplierIsRejected() {
		assertTrue(parse("{\"damage\": 0}").error().isPresent());
		assertTrue(parse("{\"damage\": -1}").error().isPresent());
	}
}
