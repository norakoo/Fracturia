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
