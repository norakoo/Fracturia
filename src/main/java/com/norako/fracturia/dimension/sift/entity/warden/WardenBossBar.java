package com.norako.fracturia.dimension.sift.entity.warden;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.network.payload.BossBarStylePayload;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.warden.Warden;

/**
 * La barre de boss d'un Warden, côté serveur. Elle se remplit pendant qu'il sort du sol, suit sa vie,
 * puis s'efface quand il s'effondre. Seuls les joueurs proches la voient.
 */
public final class WardenBossBar {
	/** Le client dessine ce nom avec sa propre image ; une étiquette le remplace par un texte normal. */
	public static final String NAME = "Warden, The Blinded One";
	public static final Identifier STYLE = Fracturia.id("warden");

	private static final double SHOW_RANGE = 48.0;
	/** Un peu plus loin que l'apparition, pour que la barre ne clignote pas à la limite. */
	private static final double HIDE_RANGE = 64.0;

	private final Warden warden;
	private final ServerBossEvent event = new ServerBossEvent(UUID.randomUUID(), Component.literal(NAME),
		BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);
	private int emergingTicks;

	public WardenBossBar(Warden warden) {
		this.warden = warden;
	}

	public void tick(ServerLevel level) {
		if (warden.isDeadOrDying() && warden.deathTime >= WardenDeath.FALL) {
			event.removeAllPlayers();
			return;
		}
		Component customName = warden.getCustomName();
		event.setName(customName != null ? customName : Component.literal(NAME));
		event.setProgress(progress());
		for (ServerPlayer player : List.copyOf(event.getPlayers())) {
			if (player.level() != level || !warden.closerThan(player, HIDE_RANGE)) {
				event.removePlayer(player);
			}
		}
		for (ServerPlayer player : level.players()) {
			if (warden.closerThan(player, SHOW_RANGE) && !event.getPlayers().contains(player)) {
				ServerPlayNetworking.send(player, new BossBarStylePayload(event.getId(), STYLE));
				event.addPlayer(player);
			}
		}
	}

	/** Le Warden a disparu pour ce joueur : mort, enfoui, ou trop loin. */
	public void hide(ServerPlayer player) {
		event.removePlayer(player);
	}

	private float progress() {
		float health = warden.getHealth() / warden.getMaxHealth();
		if (!warden.hasPose(Pose.EMERGING)) {
			return health;
		}
		emergingTicks++;
		return health * Math.min(1.0F, (float) emergingTicks / WardenEmergence.ROAR_START);
	}
}
