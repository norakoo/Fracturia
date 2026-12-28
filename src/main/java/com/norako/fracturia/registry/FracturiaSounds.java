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

	/** Les sons de l'Enderman du jeu, un par un : le jeu, lui, en tire un au hasard. */
	public static final SoundEvent ENDERMAN_SNAP = register("entity.enderman.snap");
	public static final SoundEvent ENDERMAN_RUSH = register("entity.enderman.rush");
	public static final SoundEvent ENDERMAN_SCREAM_1 = register("entity.enderman.scream1");
	public static final SoundEvent ENDERMAN_SCREAM_2 = register("entity.enderman.scream2");
	public static final SoundEvent ENDERMAN_SCREAM_3 = register("entity.enderman.scream3");
	public static final SoundEvent ENDERMAN_SCREAM_4 = register("entity.enderman.scream4");

	// ===== THE SIFT =====

	/** Les 8 notes de l'autel du Sift, de gauche à droite. */
	public static final List<SoundEvent> SIFT_NOTES = IntStream.rangeClosed(1, 8)
		.mapToObj(note -> register("block.sift.note" + note))
		.toList();

	/** La pioche en Résonite près d'un filon de Siftite. */
	public static final SoundEvent RESONITE_HUM = register("item.resonite.hum");

	/** La Forge d'âmes : le diapason qui vibre pendant l'accord, puis la pièce accordée. */
	public static final SoundEvent SOUL_FORGE_TUNING = register("block.soul_forge.tuning");
	public static final SoundEvent SOUL_FORGE_TUNED = register("block.soul_forge.tuned");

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
