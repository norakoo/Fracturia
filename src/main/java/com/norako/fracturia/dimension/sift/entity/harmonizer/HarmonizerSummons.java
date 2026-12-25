package com.norako.fracturia.dimension.sift.entity.harmonizer;

import com.norako.fracturia.registry.FracturiaAttachments;
import com.norako.fracturia.registry.FracturiaEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Les Sifters qu'un Harmonizer appelle en rugissant. Les failles d'où ils sortent sont calculées de la même façon
 * par le serveur et par le joueur, qui les dessine : rien d'autre n'est envoyé.
 */
public final class HarmonizerSummons {
	/** Combien de Sifters invoqués vivent autour de lui, au plus. */
	private static final int MAX_ALIVE = 7;
	private static final double COUNT_RANGE = 48.0;

	/** Chances de chacun, sur leur total. Jamais d'autre Harmonizer. */
	private record Choice(EntityType<? extends Mob> type, int weight) {
	}

	private static final List<Choice> CHOICES = List.of(
		new Choice(FracturiaEntities.NESTER, 35),
		new Choice(FracturiaEntities.SENTINEL, 35),
		new Choice(FracturiaEntities.SEEDLING, 12),
		new Choice(FracturiaEntities.POLLINATOR, 12),
		new Choice(FracturiaEntities.SPROUT, 6));

	/** Les failles s'ouvrent l'une après l'autre, à partir de ce moment du cri, puis leur Sifter en jaillit. */
	private static final int FIRST_RIFT = 31;
	private static final int RIFT_INTERVAL = 2;
	private static final int RIFT_TO_ARRIVAL = 6;

	/** Distances essayées l'une après l'autre, jusqu'à trouver un sol. */
	private static final double[] DISTANCES = {5.5, 4.5, 6.5, 3.5, 2.5};
	private static final int SEARCH_UP = 5;
	private static final int SEARCH_DOWN = 8;

	private HarmonizerSummons() {
	}

	/** Combien il peut encore en appeler. */
	static int room(Harmonizer harmonizer) {
		int alive = harmonizer.level().getEntitiesOfClass(Mob.class, harmonizer.getBoundingBox().inflate(COUNT_RANGE),
			mob -> mob.isAlive() && mob.hasAttached(FracturiaAttachments.SUMMONED_AT)).size();
		return Math.max(0, MAX_ALIVE - alive);
	}

	/** Moment du cri où s'ouvre une faille. */
	public static int opening(int rift) {
		return FIRST_RIFT + rift * RIFT_INTERVAL;
	}

	static int arrival(int rift) {
		return opening(rift) + RIFT_TO_ARRIVAL;
	}

	/** Les failles, en cercle autour de lui. Une direction sans aucun sol n'en a pas. */
	static List<Vec3> rifts(Harmonizer harmonizer, int count) {
		List<Vec3> rifts = new ArrayList<>();
		for (int i = 0; i < count; i++) {
			float angle = harmonizer.getId() + i * Mth.TWO_PI / count;
			for (double distance : DISTANCES) {
				Vec3 rift = ground(harmonizer.level(), harmonizer.getX() + Mth.cos(angle) * distance, harmonizer.getY(), harmonizer.getZ() + Mth.sin(angle) * distance);
				if (rift != null) {
					rifts.add(rift);
					break;
				}
			}
		}
		return rifts;
	}

	private static Vec3 ground(Level level, double x, double y, double z) {
		BlockPos start = BlockPos.containing(x, y, z);
		for (int i = 0; i <= 2 * SEARCH_DOWN; i++) {
			// Le sol le plus proche de sa hauteur d'abord : 0, -1, 1, -2, 2...
			int step = i % 2 == 0 ? i / 2 : -(i + 1) / 2;
			if (step > SEARCH_UP) {
				continue;
			}
			BlockPos pos = start.above(step);
			boolean open = level.getBlockState(pos).getCollisionShape(level, pos).isEmpty() && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty();
			if (open && level.getBlockState(pos.below()).isCollisionShapeFullBlock(level, pos.below())) {
				return new Vec3(x, pos.getY(), z);
			}
		}
		return null;
	}

	static void summon(ServerLevel level, Harmonizer harmonizer, Vec3 rift) {
		Mob sifter = pick(level.getRandom()).create(level, EntitySpawnReason.MOB_SUMMONED);
		if (sifter == null) {
			return;
		}
		sifter.snapTo(rift.x, rift.y, rift.z, level.getRandom().nextFloat() * 360.0F, 0.0F);
		if (!level.noCollision(sifter)) {
			sifter.snapTo(harmonizer.getX(), harmonizer.getY(), harmonizer.getZ(), sifter.getYRot(), 0.0F);
		}
		sifter.finalizeSpawn(level, level.getCurrentDifficultyAt(sifter.blockPosition()), EntitySpawnReason.MOB_SUMMONED, null);
		sifter.setAttached(FracturiaAttachments.SUMMONED_AT, level.getGameTime());
		sifter.setTarget(harmonizer.getTarget());
		sifter.setDeltaMovement(0.0, 0.4, 0.0);
		level.addFreshEntity(sifter);
		sifter.playSound(SoundEvents.EVOKER_FANGS_ATTACK, 1.0F, 0.7F);
	}

	private static EntityType<? extends Mob> pick(RandomSource random) {
		int roll = random.nextInt(CHOICES.stream().mapToInt(Choice::weight).sum());
		for (Choice choice : CHOICES) {
			roll -= choice.weight;
			if (roll < 0) {
				return choice.type;
			}
		}
		return FracturiaEntities.NESTER;
	}
}
