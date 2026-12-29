package com.norako.fracturia.dimension.sift.soul;

import com.norako.fracturia.registry.FracturiaAttachments;
import com.norako.fracturia.registry.FracturiaTriggers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Point d'entrée unique pour lire et changer les âmes d'un joueur.
 */
public final class Souls {
	private Souls() {
	}

	/** Marche aussi côté client, pour le joueur lui-même. */
	public static SoulReserve get(Player player) {
		return player.getAttachedOrElse(FracturiaAttachments.SOULS, SoulReserve.EMPTY);
	}

	/** Remplace le nombre d'âmes, dans la limite de la lanterne. @return le nombre d'âmes obtenu */
	public static int set(ServerPlayer player, int amount) {
		SoulReserve before = get(player);
		SoulReserve after = before.withSouls(amount);
		if (!after.equals(before)) {
			player.setAttached(FracturiaAttachments.SOULS, after);
			if (after.souls() == after.capacity()) {
				FracturiaTriggers.SOUL_LANTERN_FILLED.trigger(player);
			}
		}
		return after.souls();
	}

	/** Ajoute des âmes. @return ce qui est vraiment entré dans la lanterne */
	public static int add(ServerPlayer player, int amount) {
		int before = get(player).souls();
		return set(player, before + amount) - before;
	}

	/** Agrandit la lanterne avec le Cœur d'un boss, une seule fois pour chacun. */
	public static void absorb(ServerPlayer player, BossHeart heart) {
		SoulReserve after = get(player).withHeart(heart);
		player.setAttached(FracturiaAttachments.SOULS, after);
		if (after.hearts().size() == BossHeart.values().length) {
			FracturiaTriggers.ALL_HEARTS_ABSORBED.trigger(player);
		}
	}

	/** Retire des âmes. @return ce qui a vraiment été retiré */
	public static int remove(ServerPlayer player, int amount) {
		return -add(player, -amount);
	}
}
