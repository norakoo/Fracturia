package com.norako.fracturia.entity.boss.test;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.entity.boss.FracturiaBoss;
import com.norako.fracturia.lore.CelestialExecutor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Boss de test TEMPORAIRE, pour vérifier la barre de boss et les phases.
 * Il sera supprimé quand le premier vrai boss existera.
 *
 * <p>Trois phases : il passe en phase 1 à 66 % de vie et en phase 2 à 33 %.
 * À chaque phase, il accélère et sa barre change de couleur.
 * Pour tester la victoire, il compte TEMPORAIREMENT comme Arkonie (boss de la 1.0).
 */
public class TestBoss extends FracturiaBoss {
	private static final float[] PHASE_THRESHOLDS = {0.66f, 0.33f};
	private static final double BASE_SPEED = 0.25;

	public TestBoss(EntityType<? extends TestBoss> type, Level level) {
		super(type, level, BossEvent.BossBarColor.PURPLE);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, 100.0)
			.add(Attributes.ATTACK_DAMAGE, 6.0)
			.add(Attributes.MOVEMENT_SPEED, BASE_SPEED)
			.add(Attributes.FOLLOW_RANGE, 32.0)
			.add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0, false));
		this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.8));
		this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 16.0f));
		this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
		this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}

	@Override
	protected Identifier barStyle() {
		return Fracturia.id("test_boss");
	}

	/** TEMPORAIRE : le vrai boss d'Arkonie le remplacera. */
	@Override
	protected CelestialExecutor defeatedExecutor() {
		return CelestialExecutor.ARKONIE;
	}

	@Override
	protected float[] phaseThresholds() {
		return PHASE_THRESHOLDS;
	}

	@Override
	protected void onPhaseChanged(int previousPhase, int newPhase) {
		this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(BASE_SPEED + 0.05 * newPhase);
		this.bossEvent().setColor(newPhase == 1 ? BossEvent.BossBarColor.YELLOW : BossEvent.BossBarColor.RED);
		for (ServerPlayer player : this.bossEvent().getPlayers()) {
			player.sendSystemMessage(Component.translatable("entity.fracturia.test_boss.phase", newPhase));
		}
	}
}
