package com.norako.fracturia.client.entity.player;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** La poussière que soulève un joueur, de la couleur du sol, et les éclats sous ses outils. Purement visuel. */
final class PlayerDust {
	/** La poussière est plus grise et plus claire que le sol. */
	private static final int PALE = 0xB4ACA2;
	private static final float PALENESS = 0.5F;
	/** De son corps au pied qui pousse, en blocs. */
	private static final double FOOT_BEHIND = 0.45;
	private static final double FOOT_ASIDE = 0.1;
	/** La masse tombe devant lui, en blocs. */
	private static final double SMASH_AHEAD = 1.2;
	private static final double REACH = 4.5;
	/** Où il plante son trident, en blocs. */
	private static final double TRIDENT_ASIDE = 0.55;
	private static final double TRIDENT_AHEAD = 0.27;

	private PlayerDust() {
	}

	/** Un pied pousse sur le sol en courant. */
	static void stride(Player player, boolean left) {
		double body = Math.toRadians(player.yBodyRot);
		double side = left ? FOOT_ASIDE : -FOOT_ASIDE;
		Vec3 at = player.position().add(Math.sin(body) * FOOT_BEHIND + Math.cos(body) * side, 0, -Math.cos(body) * FOOT_BEHIND + Math.sin(body) * side);
		puff(player, at, 5, 0.06, 0.035, 0.8F);
	}

	/** Il a déjà quitté le sol : la poussière part d'où il était. */
	static void jump(Player player) {
		puff(player, new Vec3(player.xo, player.yo, player.zo), 9, 0.22, 0.06, 0.75F);
	}

	/** @param height hauteur dont il est tombé, en blocs */
	static void land(Player player, double height) {
		double weight = Math.min(1, height / 5);
		puff(player, player.position(), (int) (5 + 25 * weight), 0.25, 0.06 + 0.12 * weight, (float) (0.6 + 0.6 * weight));
	}

	/** La masse s'écrase au sol : un anneau de poussière et des morceaux du sol. */
	static void smash(Player player) {
		double body = Math.toRadians(player.yBodyRot);
		Vec3 ahead = player.position().add(-Math.sin(body) * SMASH_AHEAD, 0, Math.cos(body) * SMASH_AHEAD);
		BlockHitResult ground = player.level().clip(new ClipContext(ahead.add(0, 1, 0), ahead.add(0, -1.5, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		if (ground.getType() == HitResult.Type.MISS) {
			return;
		}
		puff(player, ground.getLocation(), 34, 0.35, 0.22, 1.15F);
		chips(player.level(), player.level().getBlockState(ground.getBlockPos()), ground.getLocation(), new Vec3(0, 1, 0), 30, 0.45);
	}

	/** Le bout de son trident frappe le sol, à côté de lui. */
	static void plant(Player player, boolean left) {
		double body = Math.toRadians(player.yBodyRot);
		double side = left ? TRIDENT_ASIDE : -TRIDENT_ASIDE;
		Vec3 at = player.position().add(-Math.sin(body) * TRIDENT_AHEAD + Math.cos(body) * side, 0, Math.cos(body) * TRIDENT_AHEAD + Math.sin(body) * side);
		puff(player, at, 7, 0.08, 0.06, 0.5F);
	}

	/** Son outil touche un bloc. */
	static void strike(Player player) {
		Minecraft minecraft = Minecraft.getInstance();
		HitResult hit = player == minecraft.player ? minecraft.hitResult : player.pick(REACH, 1, false);
		if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK) {
			chips(player.level(), player.level().getBlockState(block.getBlockPos()), hit.getLocation(), block.getDirection().getUnitVec3(), 7, 0.12);
		}
	}

	private static double amount() {
		ParticleStatus status = Minecraft.getInstance().options.particles().get();
		return status == ParticleStatus.ALL ? 1 : status == ParticleStatus.DECREASED ? 0.5 : 0;
	}

	private static void chips(Level level, BlockState state, Vec3 at, Vec3 out, int count, double spread) {
		if (state.isAir()) {
			return;
		}
		RandomSource random = level.getRandom();
		BlockParticleOption chip = new BlockParticleOption(ParticleTypes.BLOCK, state);
		for (int i = 0; i < count * amount(); i++) {
			double x = random.triangle(0, spread);
			double y = random.triangle(0, spread) * (1 - Math.abs(out.y));
			double z = random.triangle(0, spread);
			level.addParticle(chip, at.x + x + 0.06 * out.x, at.y + y + 0.06 * out.y, at.z + z + 0.06 * out.z, 0.15 * out.x + 0.3 * x, 0.1 + 0.15 * out.y,
				0.15 * out.z + 0.3 * z);
		}
	}

	/** De petits nuages qui s'écartent au ras du sol. */
	private static void puff(Player player, Vec3 at, int count, double radius, double speed, float size) {
		Level level = player.level();
		BlockPos ground = BlockPos.containing(at.x, at.y - 0.2, at.z);
		if (level.getBlockState(ground).isAir()) {
			// Au bord d'un bloc, c'est celui qui le porte.
			ground = player.getOnPos();
		}
		BlockState state = level.getBlockState(ground);
		if (state.isAir() || player.isInvisible() || player.isSpectator()) {
			return;
		}
		MapColor soil = state.getMapColor(level, ground);
		// Sous l'herbe, c'est la terre qui vole.
		int color = ARGB.srgbLerp(PALENESS, ARGB.opaque((soil == MapColor.GRASS ? MapColor.DIRT : soil).col), ARGB.opaque(PALE));
		RandomSource random = level.getRandom();
		double turn = random.nextDouble() * Mth.TWO_PI;
		for (int i = 0; i < count * amount(); i++) {
			double angle = turn + Mth.TWO_PI * (i + 0.6 * random.nextDouble()) / count;
			double x = Math.cos(angle);
			double z = Math.sin(angle);
			double fast = speed * (0.6 + 0.6 * random.nextDouble());
			Particle cloud = Minecraft.getInstance().particleEngine.createParticle(ParticleTypes.POOF, at.x + radius * x, at.y + 0.08, at.z + radius * z, 0, 0, 0);
			if (cloud instanceof SingleQuadParticle quad) {
				float shade = 0.85F + 0.2F * random.nextFloat();
				quad.setColor(Math.min(1, ARGB.redFloat(color) * shade), Math.min(1, ARGB.greenFloat(color) * shade), Math.min(1, ARGB.blueFloat(color) * shade));
				quad.setParticleSpeed(x * fast, 0.02 + 0.12 * speed, z * fast);
				quad.scale(size);
				quad.setLifetime(8 + random.nextInt(8));
			}
		}
	}
}
