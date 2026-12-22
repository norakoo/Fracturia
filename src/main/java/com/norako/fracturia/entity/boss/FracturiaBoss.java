package com.norako.fracturia.entity.boss;

import com.norako.fracturia.lore.CelestialExecutor;
import com.norako.fracturia.network.payload.BossBarStylePayload;
import com.norako.fracturia.progression.FracturiaProgression;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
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
 *
 * <p>Gère enfin la victoire : chaque joueur qui a blessé le boss pendant le combat est noté.
 * À la mort du boss, si {@link #defeatedExecutor()} n'est pas {@code null}, tous ces joueurs
 * (s'ils sont encore connectés) voient leur progression avancer, puis {@link #onDefeated} est appelé.
 */
public abstract class FracturiaBoss extends Monster {
	private static final EntityDataAccessor<Integer> PHASE =
		SynchedEntityData.defineId(FracturiaBoss.class, EntityDataSerializers.INT);
	private static final String PHASE_KEY = "fracturia_phase";
	private static final String PARTICIPANTS_KEY = "fracturia_participants";

	private final ServerBossEvent bossEvent;
	/** Joueurs qui ont blessé le boss pendant ce combat (sauvegardé avec le boss). */
	private final Set<UUID> participants = new HashSet<>();
	private boolean victoryRecorded;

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

	/**
	 * L'Exécuteur Céleste que représente ce boss, ou {@code null} si sa mort ne compte pas
	 * dans la progression (Wardens spéciaux, mini-boss...).
	 */
	protected CelestialExecutor defeatedExecutor() {
		return null;
	}

	/**
	 * Appelé côté serveur à la mort du boss, une fois la progression enregistrée.
	 * {@code winners} contient les joueurs connectés qui ont participé au combat.
	 * À redéfinir pour les récompenses, cinématiques, etc.
	 */
	protected void onDefeated(ServerLevel level, Set<ServerPlayer> winners) {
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
		// Pas de changement de phase pendant l'animation de mort (coup fatal qui saute des phases).
		if (!this.isDeadOrDying()) {
			updatePhase(healthRatio);
		}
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

	/** Note chaque joueur qui blesse vraiment le boss (directement ou avec un projectile). */
	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && source.getEntity() instanceof ServerPlayer player) {
			participants.add(player.getUUID());
		}
		return hurt;
	}

	@Override
	public void die(DamageSource source) {
		super.die(source);
		if (!(this.level() instanceof ServerLevel level) || victoryRecorded) {
			return;
		}
		victoryRecorded = true;
		if (source.getEntity() instanceof ServerPlayer killer) {
			participants.add(killer.getUUID());
		}
		Set<ServerPlayer> winners = new HashSet<>();
		for (UUID id : participants) {
			ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
			if (player != null) {
				winners.add(player);
			}
		}
		CelestialExecutor executor = defeatedExecutor();
		if (executor != null) {
			for (ServerPlayer player : winners) {
				announceVictory(player, executor, FracturiaProgression.recordDefeat(player, executor));
			}
		}
		onDefeated(level, winners);
	}

	private static void announceVictory(ServerPlayer player, CelestialExecutor executor, boolean firstTime) {
		Component name = FracturiaProgression.executorName(executor);
		if (firstTime) {
			int defeated = FracturiaProgression.get(player).defeatedExecutors().size();
			player.sendSystemMessage(Component.translatable("boss.fracturia.victory.first", name, defeated, CelestialExecutor.COUNT)
				.withStyle(ChatFormatting.GOLD));
		} else {
			player.sendSystemMessage(Component.translatable("boss.fracturia.victory.again", name)
				.withStyle(ChatFormatting.GRAY));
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
		output.store(PARTICIPANTS_KEY, UUIDUtil.CODEC_SET, participants);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		this.entityData.set(PHASE, input.getIntOr(PHASE_KEY, 0));
		participants.clear();
		input.read(PARTICIPANTS_KEY, UUIDUtil.CODEC_SET).ifPresent(participants::addAll);
		bossEvent.setName(this.getDisplayName());
	}

	@Override
	public boolean canUsePortal(boolean allowPassengers) {
		return false;
	}
}
