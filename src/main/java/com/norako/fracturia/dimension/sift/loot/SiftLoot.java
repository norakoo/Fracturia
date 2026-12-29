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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Le butin des créatures du Sift : une table par famille et une par boss (data/fracturia/loot_table/sift).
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

	private static final Map<EntityType<?>, ResourceKey<LootTable>> BOSS_TABLES = Map.of(
		FracturiaEntities.HARMONIZER, table("harmonizer"),
		FracturiaEntities.HUMBLER_BURROWER, table("humbler_burrower"),
		FracturiaEntities.SIFT_WARDEN, table("sift_warden"),
		FracturiaEntities.HUMBLER_IMAGO, table("humbler_imago"),
		FracturiaEntities.MONARCH, table("monarch"));

	/** Jusqu'à cette distance, le butin d'un boss tombe aux pieds du joueur qui l'a vaincu. */
	private static final double GIFT_RANGE = 64.0;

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
		// Comme le jeu de base : le dernier joueur à l'avoir blessée compte, même si le coup fatal vient d'ailleurs.
		Player player = mob.getLastHurtByPlayer();
		if (player == null || mob.hasAttached(FracturiaAttachments.SUMMONED_AT) || !level.getGameRules().get(GameRules.MOB_DROPS)) {
			return;
		}
		ResourceKey<LootTable> table = TABLES.get(mob.getType());
		ResourceKey<LootTable> bossTable = BOSS_TABLES.get(mob.getType());
		if (table != null) {
			mob.dropFromLootTable(level, source, true, table);
		} else if (bossTable != null) {
			mob.dropFromLootTable(level, source, true, bossTable, stack -> give(level, mob, player, stack));
		}
	}

	/** L'Imago meurt au-dessus de son trou et le Burrower sous terre : leur butin y serait perdu. Il ne disparaît pas avec le temps. */
	private static void give(ServerLevel level, Mob boss, Player player, ItemStack stack) {
		Entity place = player.level() == level && player.distanceTo(boss) <= GIFT_RANGE ? player : boss;
		ItemEntity item = place.spawnAtLocation(level, stack, 1.0F);
		if (item != null) {
			item.setUnlimitedLifetime();
			item.setGlowingTag(true);
		}
	}

	private static ResourceKey<LootTable> table(String name) {
		return ResourceKey.create(Registries.LOOT_TABLE, Fracturia.id("sift/" + name));
	}
}
