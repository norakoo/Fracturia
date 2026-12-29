package com.norako.fracturia.registry;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.advancement.CorruptedMobKilledTrigger;
import com.norako.fracturia.corruption.Corruption;
import com.norako.fracturia.dimension.sift.ritual.SiftAltarDiscovery;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.advancements.triggers.PlayerTrigger;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;

/**
 * Registre des conditions d'avancement de Fracturia.
 */
public final class FracturiaTriggers {
	public static final CorruptedMobKilledTrigger CORRUPTED_MOB_KILLED =
		Registry.register(BuiltInRegistries.TRIGGER_TYPES, Fracturia.id("corrupted_mob_killed"), new CorruptedMobKilledTrigger());
	/** Le joueur voit pour la première fois l'autel d'une Ancient City. */
	public static final PlayerTrigger SIFT_ALTAR_FOUND =
		Registry.register(BuiltInRegistries.TRIGGER_TYPES, Fracturia.id("sift_altar_found"), new PlayerTrigger());
	/** L'Echo Golem vient réveiller l'autel près du joueur. */
	public static final PlayerTrigger SIFT_ALTAR_AWAKENED =
		Registry.register(BuiltInRegistries.TRIGGER_TYPES, Fracturia.id("sift_altar_awakened"), new PlayerTrigger());

	/** La lanterne à âmes du joueur est pleine. */
	public static final PlayerTrigger SOUL_LANTERN_FILLED =
		Registry.register(BuiltInRegistries.TRIGGER_TYPES, Fracturia.id("soul_lantern_filled"), new PlayerTrigger());
	/** Le joueur a absorbé le Cœur de chaque boss du Sift. */
	public static final PlayerTrigger ALL_HEARTS_ABSORBED =
		Registry.register(BuiltInRegistries.TRIGGER_TYPES, Fracturia.id("all_hearts_absorbed"), new PlayerTrigger());
	/** L'onde de feu de la Carapace de l'Imago blesse un ennemi. */
	public static final PlayerTrigger CARAPACE_WAVE_HIT =
		Registry.register(BuiltInRegistries.TRIGGER_TYPES, Fracturia.id("carapace_wave_hit"), new PlayerTrigger());

	private FracturiaTriggers() {
	}

	public static void register() {
		SiftAltarDiscovery.register();
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (Corruption.isCorrupted(entity) && entity.getKillCredit() instanceof ServerPlayer player) {
				CORRUPTED_MOB_KILLED.trigger(player, entity.getType());
			}
		});
	}
}
