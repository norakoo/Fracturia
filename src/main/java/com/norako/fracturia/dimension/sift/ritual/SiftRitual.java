package com.norako.fracturia.dimension.sift.ritual;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.norako.fracturia.dimension.sift.entity.echo_golem.EchoGolem;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;

/**
 * Le rituel d'une Ancient City.
 *
 * @param slots    les 8 ardoises sonores, de gauche à droite
 * @param given    les ardoises qui reçoivent leur bloc musical dès le départ
 * @param melody   l'ordre dans lequel il faudra jouer les ardoises, tiré au hasard pour chaque cité
 * @param ticks    temps écoulé depuis l'appel de la corne, jusqu'à la dernière ardoise allumée
 * @param played   les ardoises déjà jouées par les joueurs, dans l'ordre
 * @param silenced vrai après une erreur : l'autel est éteint jusqu'au retour de l'Echo Golem
 * @param opening  temps écoulé depuis la réussite de la mélodie, jusqu'à l'ouverture complète du portail
 */
public record SiftRitual(List<BlockPos> slots, List<Integer> given, List<Integer> melody, int ticks,
	List<Integer> played, boolean silenced, int opening) {
	public static final int GIVEN_NOTES = 5;
	/** Temps entre deux ardoises qui s'allument : elles occupent toute la danse de l'Echo Golem. */
	private static final int REVEAL_INTERVAL = EchoGolem.DANCE_TICKS / SiftAltar.SLOTS;
	private static final int REVEAL_END = EchoGolem.APPEAR_TICKS + EchoGolem.DANCE_TICKS;

	public static final Codec<SiftRitual> CODEC = RecordCodecBuilder.create(instance -> instance.group(
		BlockPos.CODEC.listOf().fieldOf("slots").forGetter(SiftRitual::slots),
		Codec.INT.listOf().fieldOf("given").forGetter(SiftRitual::given),
		Codec.INT.listOf().fieldOf("melody").forGetter(SiftRitual::melody),
		Codec.INT.fieldOf("ticks").forGetter(SiftRitual::ticks),
		Codec.INT.listOf().optionalFieldOf("played", List.of()).forGetter(SiftRitual::played),
		Codec.BOOL.optionalFieldOf("silenced", false).forGetter(SiftRitual::silenced),
		Codec.INT.optionalFieldOf("opening", 0).forGetter(SiftRitual::opening)
	).apply(instance, SiftRitual::new));

	public static SiftRitual create(List<BlockPos> slots, RandomSource random) {
		return new SiftRitual(slots, shuffledSlots(random).subList(0, GIVEN_NOTES), shuffledSlots(random), 0, List.of(), false, 0);
	}

	private static List<Integer> shuffledSlots(RandomSource random) {
		return List.copyOf(Util.toShuffledList(IntStream.range(0, SiftAltar.SLOTS).boxed(), random));
	}

	public boolean isRevealing() {
		return ticks < REVEAL_END;
	}

	/** L'ardoise à allumer à cet instant, ou -1. La première attend que le golem soit sorti du sol. */
	public int slotToReveal() {
		int danceTicks = ticks - EchoGolem.APPEAR_TICKS;
		return danceTicks >= 0 && danceTicks % REVEAL_INTERVAL == 0 ? danceTicks / REVEAL_INTERVAL : -1;
	}

	public SiftRitual tick() {
		return new SiftRitual(slots, given, melody, ticks + 1, played, silenced, opening);
	}

	/** Vrai quand les 8 notes ont été jouées dans le bon ordre. */
	public boolean isSolved() {
		return played.equals(melody);
	}

	/** Vrai entre la réussite de la mélodie et la fin de la pousse de la membrane. */
	public boolean isOpening() {
		return isSolved() && opening <= SiftOpening.DURATION;
	}

	public SiftRitual open() {
		return new SiftRitual(slots, given, melody, ticks, played, silenced, opening + 1);
	}

	/** Ajoute une note à la séquence des joueurs. */
	public SiftRitual play(int slot) {
		List<Integer> notes = new ArrayList<>(played);
		notes.add(slot);
		return new SiftRitual(slots, given, melody, ticks, List.copyOf(notes), silenced, opening);
	}

	/** Les joueurs se sont trompés : la séquence repart de zéro et l'autel s'éteint. */
	public SiftRitual silence() {
		return new SiftRitual(slots, given, melody, ticks, List.of(), true, opening);
	}

	/** L'Echo Golem revient rallumer l'autel, sans offrir de nouveaux blocs. La mélodie reste la même. */
	public SiftRitual recall() {
		return new SiftRitual(slots, List.of(), melody, 0, List.of(), false, opening);
	}
}
