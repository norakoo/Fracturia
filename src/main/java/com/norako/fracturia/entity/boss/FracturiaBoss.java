package com.norako.fracturia.entity.boss;

import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;

/**
 * Base commune de tous les boss de Fracturia (Exécuteurs Célestes, Wardens spéciaux...).
 *
 * <p>Gère la barre de boss affichée en haut de l'écran : elle suit la vie du boss,
 * apparaît pour les joueurs proches et prend le nom du boss.
 * Un boss ne disparaît jamais tout seul et ne traverse pas les portails.
 */
public abstract class FracturiaBoss extends Monster {
	private final ServerBossEvent bossEvent;

	protected FracturiaBoss(EntityType<? extends FracturiaBoss> type, Level level, BossEvent.BossBarColor barColor) {
		super(type, level);
		this.bossEvent = new ServerBossEvent(UUID.randomUUID(), this.getDisplayName(), barColor, BossEvent.BossBarOverlay.PROGRESS);
		this.setPersistenceRequired();
	}

	/** La barre de boss, pour que chaque boss puisse la modifier (couleur, brouillard, musique...). */
	protected ServerBossEvent bossEvent() {
		return bossEvent;
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
	}

	@Override
	public void startSeenByPlayer(ServerPlayer player) {
		super.startSeenByPlayer(player);
		bossEvent.addPlayer(player);
	}

	@Override
	public void stopSeenByPlayer(ServerPlayer player) {
		super.stopSeenByPlayer(player);
		bossEvent.removePlayer(player);
	}

	@Override
	public void setCustomName(Component name) {
		super.setCustomName(name);
		bossEvent.setName(this.getDisplayName());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		bossEvent.setName(this.getDisplayName());
	}

	@Override
	public boolean canUsePortal(boolean allowPassengers) {
		return false;
	}
}
