package com.norako.fracturia.dimension.sift.entity.singer;

import com.norako.fracturia.dimension.sift.entity.echo_golem.EchoGolemBurrow;
import com.norako.fracturia.dimension.sift.entity.echo_golem.EchoRefuge;
import com.norako.fracturia.dimension.sift.entity.echo_golem.WildEchoGolem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.VibrationParticleOption;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.level.gameevent.BlockPositionSource;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

/** La naissance d'un Echo Golem : le Singer chante, des âmes se rassemblent en cube, et un golem sort de terre dessous. */
final class SingerCreation {
	/** Un Singer ne crée rien si autant de golems vivent déjà autour de lui. */
	static final int MAX_GOLEMS = 4;
	private static final double GOLEMS_RANGE = 24.0;

	/** Distance entre lui et le nouveau golem. */
	private static final float MIN_DISTANCE = 2.6F;
	private static final float MAX_DISTANCE = 4.0F;

	/** Moments de sa chanson : le cube apparaît, puis reçoit des âmes. */
	private static final int CUBE = 8;
	private static final int LAST_SOUL = 62;
	private static final int SOUL_INTERVAL = 4;
	private static final int SOUL_FLIGHT = 14;
	/** Le cube flotte à cette hauteur. */
	private static final double CUBE_HEIGHT = 2.2;

	private final Singer singer;
	private @Nullable Vec3 place;

	SingerCreation(Singer singer) {
		this.singer = singer;
	}

	static boolean hasRoom(Singer singer) {
		return EchoRefuge.golemsAround(singer, GOLEMS_RANGE).size() < MAX_GOLEMS;
	}

	/** Cherche une place près de lui et se tourne vers elle. @return faux s'il n'y en a pas */
	boolean prepare(ServerLevel level) {
		Optional<Vec3> found = EchoGolemBurrow.findExit(level, singer, singer.getRandom().nextFloat() * Mth.TWO_PI, MIN_DISTANCE, MAX_DISTANCE);
		place = found.orElse(null);
		found.ifPresent(singer::face);
		return place != null;
	}

	void tick(ServerLevel level, int time) {
		if (place == null) {
			return;
		}
		if (time == CUBE) {
			WildEchoGolem.bear(level, place, singer.getYRot());
			level.playSound(null, BlockPos.containing(place), SoundEvents.SCULK_CATALYST_BLOOM, singer.getSoundSource(), 1.5F, 0.8F);
		}
		if (time >= CUBE && time <= LAST_SOUL && time % SOUL_INTERVAL == 0) {
			sendSoul(level, singer.mouth());
			// Des âmes viennent aussi de partout autour
			float angle = singer.getRandom().nextFloat() * Mth.TWO_PI;
			sendSoul(level, place.add(Mth.cos(angle) * 4.0, 0.3, Mth.sin(angle) * 4.0));
		}
	}

	private void sendSoul(ServerLevel level, Vec3 from) {
		BlockPos cube = BlockPos.containing(place.add(0.0, CUBE_HEIGHT, 0.0));
		level.sendParticles(new VibrationParticleOption(new BlockPositionSource(cube), SOUL_FLIGHT), from.x, from.y, from.z, 1, 0.0, 0.0, 0.0, 0.0);
	}
}
