package com.norako.fracturia.client.entity.player;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.phys.Vec3;

/** Les lueurs turquoise d'un trident enchanté avec Loyauté, quand il revient à son maître. Purement visuel. */
final class RecallSparks {
	/** Une lueur tous les tant de blocs, sur le chemin du trident. */
	private static final double SPACING = 0.35;
	private static final int MOST = 8;
	/** Où il rattrape le trident, en blocs : la hauteur, puis devant lui. */
	private static final double CATCH_HEIGHT = 1.15;
	private static final double CATCH_AHEAD = 0.75;
	/** Tout près de ses yeux, les lueurs sont plus petites. */
	private static final float CATCH_SIZE = 0.4F;

	private RecallSparks() {
	}

	/** Il s'arrache de là où il était planté. */
	static void leave(ThrownTrident trident) {
		burst(trident.level().getRandom(), trident.position(), 16, 0.35, 1);
	}

	/** Il vole vers son maître, et laisse un sillage qui tourne autour de lui. */
	static void fly(ThrownTrident trident) {
		RandomSource random = trident.level().getRandom();
		Vec3 from = new Vec3(trident.xo, trident.yo, trident.zo);
		Vec3 path = trident.position().subtract(from);
		int count = Math.clamp((int) Math.ceil(path.length() / SPACING), 1, MOST);
		for (int i = 0; i < count; i++) {
			double along = (i + random.nextDouble()) / count;
			double turn = (trident.tickCount + along) * 1.3;
			Vec3 at = from.add(path.scale(along)).add(0.22 * Math.cos(turn), 0.22 * Math.sin(turn), 0.22 * Math.sin(turn + 1));
			spark(at, path.scale(0.12), 1);
		}
	}

	/** Il le rattrape. */
	static void caught(Player player) {
		double body = Math.toRadians(player.yBodyRot);
		burst(player.level().getRandom(), player.position().add(-Math.sin(body) * CATCH_AHEAD, CATCH_HEIGHT, Math.cos(body) * CATCH_AHEAD), 12, 0.25, CATCH_SIZE);
	}

	private static void spark(Vec3 at, Vec3 speed, float size) {
		if (Minecraft.getInstance().options.particles().get() == ParticleStatus.MINIMAL) {
			return;
		}
		Particle spark = Minecraft.getInstance().particleEngine.createParticle(ParticleTypes.GLOW, at.x, at.y, at.z, 0, 0, 0);
		if (spark != null) {
			spark.setParticleSpeed(speed.x, speed.y, speed.z);
			spark.scale(size);
			spark.setLifetime(10 + Minecraft.getInstance().particleEngine.getRandom().nextInt(10));
		}
	}

	private static void burst(RandomSource random, Vec3 at, int count, double radius, float size) {
		for (int i = 0; i < count; i++) {
			double angle = Mth.TWO_PI * (i + random.nextDouble()) / count;
			double x = Math.cos(angle);
			double z = Math.sin(angle);
			double y = random.triangle(0, 1);
			spark(at.add(radius * x, radius * y, radius * z), new Vec3(0.13 * x, 0.1 * y + 0.03, 0.13 * z), size);
		}
	}
}
