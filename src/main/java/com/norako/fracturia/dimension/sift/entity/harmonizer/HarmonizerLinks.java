package com.norako.fracturia.dimension.sift.entity.harmonizer;

import com.norako.fracturia.dimension.sift.entity.SiftCreature;
import com.norako.fracturia.dimension.sift.entity.SiftersBoost;
import net.minecraft.world.entity.Mob;

import java.util.Comparator;
import java.util.Iterator;
import java.util.List;

/**
 * Les liens de vie d'un Harmonizer, côté serveur : jusqu'à quatre Sifters à la fois, sans limite de temps.
 * Seule la mort les rompt, la sienne ou celle du Sifter lié.
 */
final class HarmonizerLinks {
	static final int MAX = 4;

	private static final double RANGE = 16.0;
	/** Pause avant de pouvoir lier d'autres Sifters. */
	private static final int REST = 200;
	/** Un point de vie rendu tous les tant de ticks. */
	private static final int HEAL_INTERVAL = 10;

	private final Harmonizer harmonizer;
	/** Un Sifter, ou rien, par faisceau. */
	private final Mob[] allies = new Mob[MAX];
	/** Le faisceau l'a atteint : il est renforcé. */
	private final boolean[] linked = new boolean[MAX];
	private int nextLink;

	HarmonizerLinks(Harmonizer harmonizer) {
		this.harmonizer = harmonizer;
	}

	boolean isReady() {
		return harmonizer.tickCount >= nextLink && hasFreeBeam() && !candidates().isEmpty();
	}

	private boolean hasFreeBeam() {
		for (Mob ally : allies) {
			if (ally == null) {
				return true;
			}
		}
		return false;
	}

	/** Les Sifters que personne n'aide encore, le plus proche d'abord. */
	private List<Mob> candidates() {
		return harmonizer.level().getEntitiesOfClass(Mob.class, harmonizer.getBoundingBox().inflate(RANGE), this::isCandidate).stream()
			.sorted(Comparator.comparingDouble(harmonizer::distanceToSqr))
			.toList();
	}

	private boolean isCandidate(Mob mob) {
		return mob.isAlive() && mob instanceof SiftCreature && !(mob instanceof Harmonizer) && !SiftersBoost.isLinked(mob) && harmonizer.distanceTo(mob) <= RANGE;
	}

	/** Il choisit ceux qu'il va lier. */
	void choose() {
		nextLink = harmonizer.tickCount + REST;
		Iterator<Mob> candidates = candidates().iterator();
		for (int slot = 0; slot < MAX && candidates.hasNext(); slot++) {
			if (allies[slot] == null) {
				allies[slot] = candidates.next();
			}
		}
	}

	/** Les nouveaux faisceaux partent. */
	void shoot() {
		for (int slot = 0; slot < MAX; slot++) {
			harmonizer.showBeam(slot, allies[slot]);
		}
	}

	/** Les nouveaux faisceaux arrivent. Entre-temps, un Sprout a pu être plus rapide : un Sifter n'a qu'un lien à la fois. */
	void strengthen() {
		for (int slot = 0; slot < MAX; slot++) {
			if (allies[slot] == null || linked[slot]) {
				continue;
			}
			if (SiftersBoost.isLinked(allies[slot])) {
				release(slot);
			} else {
				SiftersBoost.link(allies[slot]);
				linked[slot] = true;
			}
		}
	}

	/** Soigne les Sifters liés. Vrai si l'un d'eux vient de mourir. */
	boolean tick() {
		boolean broken = false;
		for (int slot = 0; slot < MAX; slot++) {
			Mob ally = allies[slot];
			if (ally == null) {
				continue;
			}
			if (!ally.isAlive()) {
				broken |= linked[slot] && ally.isDeadOrDying();
				release(slot);
			} else if (linked[slot] && harmonizer.tickCount % HEAL_INTERVAL == 0) {
				ally.heal(1.0F);
			}
		}
		return broken;
	}

	void release() {
		for (int slot = 0; slot < MAX; slot++) {
			release(slot);
		}
	}

	private void release(int slot) {
		if (linked[slot]) {
			SiftersBoost.unlink(allies[slot]);
			linked[slot] = false;
		}
		allies[slot] = null;
		harmonizer.showBeam(slot, null);
	}
}
