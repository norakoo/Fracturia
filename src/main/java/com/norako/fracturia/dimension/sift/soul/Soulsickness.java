package com.norako.fracturia.dimension.sift.soul;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.registry.FracturiaAttachments;
import com.norako.fracturia.registry.FracturiaEffects;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** Le mal des âmes : la créature brûle d'un feu bleu et perd de la vie peu à peu. Un joueur perd aussi des âmes. */
public final class Soulsickness extends MobEffect {
	private static final ResourceKey<DamageType> DAMAGE_TYPE = ResourceKey.create(Registries.DAMAGE_TYPE, Fracturia.id("soulsickness"));
	private static final float DAMAGE = 1.0F;
	private static final int LOST_SOULS = 1;
	private static final int INTERVAL = 20;
	/** Durée du mal une fois sorti de la piscine, en ticks. */
	private static final int DURATION = 80;
	/** Les flammes durent jusqu'à la prochaine morsure, et un peu plus. Si on guérit avant, elles s'éteignent vite. */
	private static final int FLAMES = INTERVAL + 5;

	public Soulsickness() {
		super(MobEffectCategory.HARMFUL, 0x39D2E4, ParticleTypes.SOUL_FIRE_FLAME);
	}

	/** Rend malade, ou prolonge le mal. Rien n'arrive à un joueur en créatif. */
	public static void infect(LivingEntity victim, Entity source) {
		if (!victim.isInvulnerable() && !(victim instanceof ServerPlayer player && (player.isCreative() || player.isSpectator()))) {
			victim.addEffect(new MobEffectInstance(FracturiaEffects.SOULSICKNESS, DURATION), source);
		}
	}

	/** Marche aussi côté client, pour toutes les créatures : leurs effets n'y sont pas connus, seulement leurs flammes. */
	public static boolean isBurning(Entity entity) {
		Long until = entity.getAttached(FracturiaAttachments.SOUL_FIRE_UNTIL);
		return until != null && entity.isAlive() && entity.level().getGameTime() < until;
	}

	private static void burn(LivingEntity victim) {
		victim.setAttached(FracturiaAttachments.SOUL_FIRE_UNTIL, victim.level().getGameTime() + FLAMES);
	}

	@Override
	public void onEffectStarted(LivingEntity victim, int amplifier) {
		if (!victim.level().isClientSide()) {
			burn(victim);
		}
	}

	/** La piscine prolonge sans cesse le mal : c'est donc l'horloge de la victime qui donne le rythme, pas la durée restante. */
	@Override
	public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
		return true;
	}

	@Override
	public boolean applyEffectTick(ServerLevel level, LivingEntity victim, int amplifier) {
		if (victim.tickCount % INTERVAL == 0) {
			burn(victim);
			victim.hurtServer(level, level.damageSources().source(DAMAGE_TYPE), DAMAGE);
			if (victim instanceof ServerPlayer player) {
				Souls.remove(player, LOST_SOULS);
			}
		}
		return true;
	}
}
