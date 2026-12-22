package com.norako.fracturia.corruption.revival;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.corruption.Corruption;
import com.norako.fracturia.corruption.variant.CorruptionVariant;
import com.norako.fracturia.registry.FracturiaAttachments;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;

/**
 * Une créature qui meurt près du Sculk peut revivre corrompue : elle s'effondre, le Sculk l'enveloppe,
 * puis elle se relève. Sa première mort est annulée, donc sans butin ni expérience ;
 * une fois corrompue, elle meurt pour de bon et lâche tout son butin.
 */
public final class CorruptionRevival {
	/** Durée de la transformation (2 secondes). */
	public static final int DURATION = 40;

	/** Blocs qui corrompent : {@code data/fracturia/tags/block/corrupting.json}. */
	public static final TagKey<Block> CORRUPTING = TagKey.create(Registries.BLOCK, Fracturia.id("corrupting"));

	private CorruptionRevival() {
	}

	public static void register() {
		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, damage) -> {
			// /kill et le vide tuent toujours.
			if (!(entity instanceof Mob mob) || !(mob.level() instanceof ServerLevel level)
					|| source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || !shouldRevive(level, mob)) {
				return true;
			}
			start(level, mob);
			return false;
		});
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, damage) ->
			!isReviving(entity) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY));
	}

	/** Disponible côté serveur et côté client. */
	public static boolean isReviving(Entity entity) {
		return entity.hasAttached(FracturiaAttachments.REVIVAL_END);
	}

	/** Avancement de la transformation, de 0 à 1. */
	public static float progress(Entity entity, float partialTicks) {
		Long end = entity.getAttached(FracturiaAttachments.REVIVAL_END);
		if (end == null) {
			return 0.0f;
		}
		return Mth.clamp(1.0f - (end - entity.level().getGameTime() - partialTicks) / DURATION, 0.0f, 1.0f);
	}

	/** Appelé à chaque tick côté serveur. */
	public static void tick(ServerLevel level, Mob mob) {
		Long end = mob.getAttached(FracturiaAttachments.REVIVAL_END);
		if (end == null) {
			return;
		}
		long remaining = end - level.getGameTime();
		if (remaining <= 0) {
			finish(level, mob);
		} else if (remaining % 8 == 0) {
			play(level, mob, SoundEvents.SCULK_BLOCK_SPREAD, 1.5f, 0.8f);
		}
	}

	private static boolean shouldRevive(ServerLevel level, Mob mob) {
		if (Corruption.isCorrupted(mob)) {
			return false;
		}
		CorruptionVariant variant = Corruption.variantOf(level, mob.getType()).orElse(null);
		if (variant == null) {
			return false;
		}
		RevivalRules rules = variant.revival();
		if (touchesSculk(level, mob)) {
			return mob.getRandom().nextFloat() < rules.touchingChance();
		}
		return isSculkWithin(level, mob.blockPosition(), rules.radius()) && mob.getRandom().nextFloat() < rules.chance();
	}

	private static boolean touchesSculk(ServerLevel level, Mob mob) {
		return level.getBlockStates(mob.getBoundingBox().inflate(0.1)).anyMatch(state -> state.is(CORRUPTING));
	}

	private static boolean isSculkWithin(ServerLevel level, BlockPos center, int radius) {
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))) {
			if (pos.distSqr(center) <= radius * radius && level.getBlockState(pos).is(CORRUPTING)) {
				return true;
			}
		}
		return false;
	}

	private static void start(ServerLevel level, Mob mob) {
		mob.setHealth(1.0f);
		mob.clearFire();
		mob.setTarget(null);
		mob.getNavigation().stop();
		mob.setAttached(FracturiaAttachments.REVIVAL_END, level.getGameTime() + DURATION);
		play(level, mob, SoundEvents.SCULK_CATALYST_BLOOM, 2.0f, 0.6f);
	}

	private static void finish(ServerLevel level, Mob mob) {
		mob.removeAttached(FracturiaAttachments.REVIVAL_END);
		Corruption.corrupt(mob);
		level.sendParticles(ParticleTypes.SCULK_SOUL, mob.getX(), mob.getY(0.5), mob.getZ(), 20,
			mob.getBbWidth() * 0.5, mob.getBbHeight() * 0.3, mob.getBbWidth() * 0.5, 0.05);
		play(level, mob, SoundEvents.SCULK_SHRIEKER_SHRIEK, 0.8f, 0.6f);
		mob.playAmbientSound();
	}

	private static void play(ServerLevel level, Mob mob, SoundEvent sound, float volume, float pitch) {
		level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), sound, SoundSource.HOSTILE, volume, pitch);
	}
}
