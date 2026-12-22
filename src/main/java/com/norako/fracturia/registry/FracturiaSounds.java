package com.norako.fracturia.registry;

import com.norako.fracturia.Fracturia;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/**
 * Registre des sons joués par le serveur, rangés par dimension.
 */
public final class FracturiaSounds {
	// ===== COMMUN =====

	// ===== OVERWORLD =====

	// ===== NETHER =====

	// ===== END =====

	// ===== THE SIFT =====

	/** Les 8 notes de l'autel du Sift, de gauche à droite. */
	public static final List<SoundEvent> SIFT_NOTES = IntStream.rangeClosed(1, 8)
		.mapToObj(note -> register("block.sift.note" + note))
		.toList();

	// ===== ARKONIA =====

	// ===== BIRUNIA =====

	// ===== ICEOLIA =====

	// ===== IRIDIA =====

	// ===== LUMINIA =====

	// ===== STELLARIA =====

	// ===== VELIA =====

	// ===== ZYPHIA =====

	// ===== XYLOGIA =====

	private FracturiaSounds() {
	}

	private static SoundEvent register(String name) {
		Identifier id = Fracturia.id(name);
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
	}

	/** Force le chargement de la classe, donc l'enregistrement des sons. */
	public static void register() {
	}
}
