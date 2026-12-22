package com.norako.fracturia.corruption.ability;

import com.norako.fracturia.corruption.Corruption;
import com.norako.fracturia.corruption.variant.CorruptionAbility;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;

/** Explosion du creeper corrompu : plus puissante, et le cratère se couvre de Sculk. */
public final class SculkBlast {
	private SculkBlast() {
	}

	/** Puissance de l'explosion, multipliée comme les autres dégâts de la créature. */
	public static float power(Mob mob, float power) {
		return Corruption.hasAbility(mob, CorruptionAbility.SCULK_BLAST) ? power * Corruption.damageMultiplier(mob) : power;
	}

	/**
	 * Couvre de Sculk les blocs naturels à l'air libre autour de l'explosion : presque tous au centre,
	 * de moins en moins vers le bord. Rien si la règle {@code mob_griefing} est désactivée.
	 */
	public static void spread(ServerLevel level, Mob mob, float power) {
		if (!Corruption.hasAbility(mob, CorruptionAbility.SCULK_BLAST) || !level.getGameRules().get(GameRules.MOB_GRIEFING)) {
			return;
		}
		int radius = (int) Math.ceil(power);
		BlockPos center = mob.blockPosition();
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))) {
			double distance = Math.sqrt(pos.distSqr(center)) / (radius + 1.0);
			if (distance < 1.0 && mob.getRandom().nextDouble() > distance * distance
					&& level.getBlockState(pos).is(BlockTags.SCULK_REPLACEABLE) && isExposed(level, pos)) {
				level.setBlockAndUpdate(pos, Blocks.SCULK.defaultBlockState());
			}
		}
		level.playSound(null, center, SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.HOSTILE, 3.0f, 0.7f);
		level.sendParticles(ParticleTypes.SCULK_SOUL, mob.getX(), mob.getY() + 0.5, mob.getZ(), 40, radius * 0.4, 1.0, radius * 0.4, 0.05);
	}

	private static boolean isExposed(ServerLevel level, BlockPos pos) {
		for (Direction direction : Direction.values()) {
			if (level.getBlockState(pos.relative(direction)).isAir()) {
				return true;
			}
		}
		return false;
	}
}
