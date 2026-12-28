package com.norako.fracturia.dimension.sift.ichor;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.dimension.sift.item.SiftiteEquipment;
import com.norako.fracturia.dimension.sift.soul.Souls;
import com.norako.fracturia.registry.FracturiaBlocks;
import com.norako.fracturia.registry.FracturiaParticles;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageType;

/**
 * L'ichor boit les âmes du joueur qui y met les pieds. Quand il n'en a plus, c'est sa vie qui s'en va.
 * En bateau, on ne le touche pas. Une armure complète en Siftite protège de tout.
 */
public final class IchorTouch {
	private static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, Fracturia.id("ichor"));
	/** Une âme perdue à chaque fois. */
	private static final int DRAIN_INTERVAL = 10;
	private static final int DAMAGE_INTERVAL = 20;
	private static final float DAMAGE_AMOUNT = 2.0F;

	private IchorTouch() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % DRAIN_INTERVAL != 0) {
				return;
			}
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				if (player.isAlive() && !player.isSpectator() && !player.isCreative() && touchesIchor(player)
					&& !SiftiteEquipment.isFullyArmored(player)) {
					drain(player, server.getTickCount() % DAMAGE_INTERVAL == 0);
				}
			}
		});
	}

	private static boolean touchesIchor(ServerPlayer player) {
		return player.isInWater() && !player.isPassenger()
			&& player.level().getBlockStates(player.getBoundingBox()).anyMatch(state -> state.is(FracturiaBlocks.ICHOR));
	}

	private static void drain(ServerPlayer player, boolean canHurt) {
		ServerLevel level = player.level();
		if (Souls.remove(player, 1) > 0) {
			level.sendParticles(FracturiaParticles.SIFT_MOTE, player.getX(), player.getY() + 0.9, player.getZ(), 4, 0.3, 0.4, 0.3, 0.0);
			level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 0.6F,
				0.7F + player.getRandom().nextFloat() * 0.2F);
		} else if (canHurt) {
			player.hurtServer(level, level.damageSources().source(DAMAGE), DAMAGE_AMOUNT);
		}
	}
}
