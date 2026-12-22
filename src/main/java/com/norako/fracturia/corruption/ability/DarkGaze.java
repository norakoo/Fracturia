package com.norako.fracturia.corruption.ability;

import com.norako.fracturia.corruption.Corruption;
import com.norako.fracturia.corruption.variant.CorruptionAbility;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/** Regarder la créature dans les yeux donne l'Obscurité, sauf avec une citrouille sur la tête. */
public final class DarkGaze {
	private static final double RANGE = 48.0;
	private static final int CHECK_INTERVAL = 5;
	/** L'effet est relancé quand il lui reste moins que ce temps. */
	private static final int REFRESH_TICKS = 40;
	/** Précision du regard, comme l'Enderman de Minecraft. */
	private static final double PRECISION = 0.025;

	private DarkGaze() {
	}

	/** Appelé à chaque tick côté serveur. */
	public static void tick(ServerLevel level, Mob mob) {
		if (mob.tickCount % CHECK_INTERVAL != 0 || !Corruption.hasAbility(mob, CorruptionAbility.DARK_GAZE)) {
			return;
		}
		for (ServerPlayer player : level.players()) {
			if (player.distanceToSqr(mob) <= RANGE * RANGE && mob.canAttack(player) && !isDarkened(player)
					&& LivingEntity.PLAYER_NOT_WEARING_DISGUISE_ITEM.test(player)
					&& mob.isLookingAtMe(player, PRECISION, true, false, mob.getEyeY())) {
				Corruption.darken(player, mob);
			}
		}
	}

	private static boolean isDarkened(ServerPlayer player) {
		MobEffectInstance darkness = player.getEffect(MobEffects.DARKNESS);
		return darkness != null && !darkness.endsWithin(REFRESH_TICKS);
	}
}
