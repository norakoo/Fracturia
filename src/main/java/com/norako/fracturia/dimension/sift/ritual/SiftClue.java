package com.norako.fracturia.dimension.sift.ritual;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

/**
 * Morceau de la mélodie joué par l'autel quand un Warden du rituel meurt.
 *
 * @param slots les 8 ardoises de l'autel, de gauche à droite
 * @param notes les ardoises à faire résonner, dans l'ordre
 * @param ticks temps écoulé depuis la mort du Warden
 */
public record SiftClue(List<BlockPos> slots, List<Integer> notes, int ticks) {
	/** Le premier Warden joue 3 notes, le deuxième les 3 suivantes, le troisième les 2 dernières. */
	private static final int NOTES_PER_WARDEN = 3;
	private static final int LAST_PART = 2;
	/** Laisse passer le cri du Warden avant la première note. */
	private static final int DELAY = 50;
	private static final int INTERVAL = 25;

	/** @param placed nombre de blocs musicaux posés sur l'autel au moment de la mort du Warden */
	public static SiftClue create(SiftRitual ritual, int placed) {
		int part = Mth.clamp(placed - SiftRitual.GIVEN_NOTES, 0, LAST_PART);
		int start = part * NOTES_PER_WARDEN;
		int end = Math.min(start + NOTES_PER_WARDEN, ritual.melody().size());
		return new SiftClue(ritual.slots(), ritual.melody().subList(start, end), 0);
	}

	/** L'ardoise à faire résonner à cet instant, ou -1. */
	public int slotToPlay() {
		int elapsed = ticks - DELAY;
		return elapsed >= 0 && elapsed % INTERVAL == 0 && !isFinished() ? notes.get(elapsed / INTERVAL) : -1;
	}

	public boolean isFinished() {
		return ticks >= DELAY + notes.size() * INTERVAL;
	}

	public SiftClue tick() {
		return new SiftClue(slots, notes, ticks + 1);
	}
}
