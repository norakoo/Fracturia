package com.norako.fracturia.dimension.sift.loot;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.registry.FracturiaAttachments;
import com.norako.fracturia.registry.FracturiaEntities;
import java.util.Map;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Le butin des créatures du Sift, une table par famille (data/fracturia/loot_table/sift).
 * Il ne tombe que si un joueur a tué la créature, et jamais de celles qu'un boss a appelées.
 */
public final class SiftLoot {
	private static final ResourceKey<LootTable> SIFTERS = table("sifters");
	private static final ResourceKey<LootTable> HUMBLERS = table("humblers");
	private static final ResourceKey<LootTable> SCULKERS = table("sculkers");

	private static final Map<EntityType<?>, ResourceKey<LootTable>> TABLES = Map.ofEntries(
		Map.entry(FracturiaEntities.SEEDLING, SIFTERS),
		Map.entry(FracturiaEntities.POLLINATOR, SIFTERS),
		Map.entry(FracturiaEntities.NESTER, SIFTERS),
		Map.entry(FracturiaEntities.SENTINEL, SIFTERS),
		Map.entry(FracturiaEntities.SPROUT, SIFTERS),
		Map.entry(FracturiaEntities.HUMBLER_MITE, HUMBLERS),
		Map.entry(FracturiaEntities.HUMBLER_GRUB, HUMBLERS),
		Map.entry(FracturiaEntities.HUMBLER_NYMPH, HUMBLERS),
		Map.entry(FracturiaEntities.TRAPPER, SCULKERS),
		Map.entry(FracturiaEntities.HUNTER, SCULKERS),
		Map.entry(FracturiaEntities.SCAVENGER, SCULKERS),
		Map.entry(FracturiaEntities.STALKER, SCULKERS));

	private SiftLoot() {
	}

	public static void register() {
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof Mob mob && mob.level() instanceof ServerLevel level) {
				drop(level, mob, source);
			}
		});
	}

	private static void drop(ServerLevel level, Mob mob, DamageSource source) {
		ResourceKey<LootTable> table = TABLES.get(mob.getType());
		if (table == null || mob.hasAttached(FracturiaAttachments.SUMMONED_AT) || !level.getGameRules().get(GameRules.MOB_DROPS)) {
			return;
		}
		// Comme le jeu de base : le dernier joueur à l'avoir blessée compte, même si le coup fatal vient d'ailleurs.
		if (mob.getLastHurtByPlayer() != null) {
			mob.dropFromLootTable(level, source, true, table);
		}
	}

	private static ResourceKey<LootTable> table(String name) {
		return ResourceKey.create(Registries.LOOT_TABLE, Fracturia.id("sift/" + name));
	}
}
