package com.norako.fracturia.entity.boss;

import com.norako.fracturia.network.BossBarStylePayload;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Base commune de tous les boss de Fracturia (Exécuteurs Célestes, Wardens spéciaux...).
 *
 * <p>Gère la barre de boss affichée en haut de l'écran : elle suit la vie du boss,
 * apparaît pour les joueurs proches et prend le nom du boss.
 * Un boss ne disparaît jamais tout seul et ne traverse pas les portails.
 *
 * <p>Gère aussi les phases : chaque boss indique ses seuils de vie dans {@link #phaseThresholds()},
 * et {@link #onPhaseChanged(int, int)} est appelé à chaque changement de phase.
 * Un boss ne revient jamais à une phase précédente, même s'il se soigne.
 */
public abstract class FracturiaBoss extends Monster {
	private static final EntityDataAccessor<Integer> PHASE =
		SynchedEntityData.defineId(FracturiaBoss.class, EntityDataSerializers.INT);
	private static final String PHASE_KEY = "fracturia_phase";

	private final ServerBossEvent bossEvent;

	protected FracturiaBoss(EntityType<? extends FracturiaBoss> type, Level level, BossEvent.BossBarColor barColor) {
		super(type, level);
		this.bossEvent = new ServerBossEvent(UUID.randomUUID(), this.getDisplayName(), barColor, BossEvent.BossBarOverlay.PROGRESS);
		this.setPersistenceRequired();
	}

	/**
	 * Seuils de vie (entre 0 et 1, du plus haut au plus bas) qui déclenchent les phases suivantes.
	 * Par défaut aucun : le boss n'a qu'une phase.
	 */
	protected float[] phaseThresholds() {
		return new float[0];
	}

	/** Appelé côté serveur quand le boss change de phase. À redéfinir par chaque boss. */
	protected void onPhaseChanged(int previousPhase, int newPhase) {
	}

	/** Phase actuelle, à partir de 0. Disponible côté serveur et côté client (pour les animations). */
	public int getPhase() {
		return this.entityData.get(PHASE);
	}

	/**
	 * Style de barre de boss HD, par exemple {@code fracturia:test_boss}.
	 * Le style doit être déclaré côté client dans {@code HdBossBarStyles}
	 * (textures dans {@code textures/gui/boss_bar/NOM/}). Par défaut {@code null} : barre vanilla.
	 */
	protected Identifier barStyle() {
		return null;
	}

	/** La barre de boss, pour que chaque boss puisse la modifier (couleur, brouillard, musique...). */
	protected ServerBossEvent bossEvent() {
		return bossEvent;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(PHASE, 0);
	}

	/**
	 * La barre et les phases suivent la vie à chaque tick, même si le boss n'a pas d'IA
	 * (NoAI, boss figé pendant une cinématique...).
	 */
	@Override
	public void tick() {
		super.tick();
		if (!this.level().isClientSide()) {
			updateBossState();
		}
	}

	private void updateBossState() {
		float healthRatio = this.getHealth() / this.getMaxHealth();
		bossEvent.setProgress(healthRatio);
		updatePhase(healthRatio);
	}

	private void updatePhase(float healthRatio) {
		int current = getPhase();
		int target = BossPhases.phaseFor(healthRatio, phaseThresholds());
		while (current < target) {
			this.entityData.set(PHASE, current + 1);
			onPhaseChanged(current, current + 1);
			current++;
		}
	}

	@Override
	public void startSeenByPlayer(ServerPlayer player) {
		super.startSeenByPlayer(player);
		bossEvent.addPlayer(player);
		Identifier style = barStyle();
		if (style != null) {
			ServerPlayNetworking.send(player, new BossBarStylePayload(bossEvent.getId(), style));
		}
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
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt(PHASE_KEY, getPhase());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		this.entityData.set(PHASE, input.getIntOr(PHASE_KEY, 0));
		bossEvent.setName(this.getDisplayName());
	}

	@Override
	public boolean canUsePortal(boolean allowPassengers) {
		return false;
	}
}
