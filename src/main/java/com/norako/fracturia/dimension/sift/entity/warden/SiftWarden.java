package com.norako.fracturia.dimension.sift.entity.warden;

import com.norako.fracturia.dimension.sift.ritual.SiftRituals;
import com.norako.fracturia.registry.FracturiaBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Warden appelé par le rituel du Sift : 30 % moins résistant et moins fort que celui de base.
 * À sa mort, il lâche un bloc musical des âmes et révèle un morceau de la mélodie.
 * Il replonge dans le sol si tous les joueurs sont partis.
 */
public final class SiftWarden extends Warden {
	/** Appliqué à l'attaque sonique, dont les dégâts ne dépendent pas des attributs. */
	public static final float SONIC_BOOM_MULTIPLIER = 0.7F;
	private static final double PLAYER_RANGE = 40.0;
	private static final int ALONE_TICKS = 100;

	/** Première ardoise de l'autel qui l'a appelé. */
	private @Nullable BlockPos altar;
	private int aloneTicks;

	public SiftWarden(EntityType<? extends Monster> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Warden.createAttributes()
			.add(Attributes.MAX_HEALTH, 350.0)
			.add(Attributes.ATTACK_DAMAGE, 21.0);
	}

	public void setAltar(BlockPos altar) {
		this.altar = altar;
	}

	public boolean belongsTo(BlockPos altar) {
		return altar.equals(this.altar);
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		aloneTicks = level.hasNearbyAlivePlayer(getX(), getY(), getZ(), PLAYER_RANGE) ? 0 : aloneTicks + 1;
		if (aloneTicks >= ALONE_TICKS) {
			// Sans ces deux souvenirs, le Warden de base s'enfouit de lui-même.
			getBrain().eraseMemory(MemoryModuleType.ROAR_TARGET);
			getBrain().eraseMemory(MemoryModuleType.DIG_COOLDOWN);
		}
		super.customServerAiStep(level);
	}

	/** Les Wardens de base et ceux du rituel ne se battent pas entre eux. */
	@Override
	protected boolean considersEntityAsAlly(Entity other) {
		return other instanceof Warden || super.considersEntityAsAlly(other);
	}

	/** Le bloc tombe même si le butin des créatures est désactivé, et ne disparaît pas : le rituel en dépend. */
	@Override
	protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {
		super.dropAllDeathLoot(level, source);
		ItemEntity item = spawnAtLocation(level, FracturiaBlocks.SOUL_NOTE_BLOCK);
		if (item != null) {
			item.setUnlimitedLifetime();
		}
		if (altar != null) {
			SiftRituals.onWardenKilled(level, altar);
		}
	}
}
