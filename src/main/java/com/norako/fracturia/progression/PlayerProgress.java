package com.norako.fracturia.progression;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.norako.fracturia.lore.CelestialExecutor;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.resources.Identifier;

/**
 * Progression d'un joueur dans Fracturia. Immuable : chaque changement renvoie une nouvelle instance.
 *
 * @param defeatedExecutors   Exécuteurs Célestes vaincus
 * @param discoveredExecutors Exécuteurs Célestes découverts (révélés par le lore, ou vaincus)
 * @param visitedDimensions   dimensions où le joueur est déjà entré (identifiants, par exemple {@code fracturia:arkonia})
 */
public record PlayerProgress(Set<CelestialExecutor> defeatedExecutors, Set<CelestialExecutor> discoveredExecutors, Set<Identifier> visitedDimensions) {
	public static final PlayerProgress EMPTY = new PlayerProgress(Set.of(), Set.of(), Set.of());

	public static final Codec<CelestialExecutor> EXECUTOR_CODEC = Codec.STRING.comapFlatMap(
		id -> Arrays.stream(CelestialExecutor.values())
			.filter(executor -> executor.id().equals(id))
			.findFirst()
			.map(DataResult::success)
			.orElseGet(() -> DataResult.error(() -> "Exécuteur Céleste inconnu : " + id)),
		CelestialExecutor::id
	);

	private static final Codec<Set<CelestialExecutor>> EXECUTOR_SET_CODEC = EXECUTOR_CODEC.listOf().xmap(Set::copyOf, List::copyOf);
	private static final Codec<Set<Identifier>> DIMENSION_SET_CODEC = Identifier.CODEC.listOf().xmap(Set::copyOf, List::copyOf);

	/** Les champs ajoutés après coup sont facultatifs : les anciennes sauvegardes se chargent sans erreur. */
	public static final Codec<PlayerProgress> CODEC = RecordCodecBuilder.create(instance -> instance.group(
		EXECUTOR_SET_CODEC.optionalFieldOf("defeated_executors", Set.of()).forGetter(PlayerProgress::defeatedExecutors),
		EXECUTOR_SET_CODEC.optionalFieldOf("discovered_executors", Set.of()).forGetter(PlayerProgress::discoveredExecutors),
		DIMENSION_SET_CODEC.optionalFieldOf("visited_dimensions", Set.of()).forGetter(PlayerProgress::visitedDimensions)
	).apply(instance, PlayerProgress::new));

	public PlayerProgress {
		defeatedExecutors = Set.copyOf(defeatedExecutors);
		discoveredExecutors = Set.copyOf(discoveredExecutors);
		visitedDimensions = Set.copyOf(visitedDimensions);
	}

	public boolean hasDefeated(CelestialExecutor executor) {
		return defeatedExecutors.contains(executor);
	}

	/** Un Exécuteur vaincu est forcément découvert. */
	public boolean hasDiscovered(CelestialExecutor executor) {
		return discoveredExecutors.contains(executor) || defeatedExecutors.contains(executor);
	}

	public boolean hasVisited(Identifier dimension) {
		return visitedDimensions.contains(dimension);
	}

	public PlayerProgress withDefeated(CelestialExecutor executor) {
		return new PlayerProgress(plus(defeatedExecutors, executor), plus(discoveredExecutors, executor), visitedDimensions);
	}

	public PlayerProgress withDiscovered(CelestialExecutor executor) {
		return new PlayerProgress(defeatedExecutors, plus(discoveredExecutors, executor), visitedDimensions);
	}

	public PlayerProgress withVisited(Identifier dimension) {
		return new PlayerProgress(defeatedExecutors, discoveredExecutors, plus(visitedDimensions, dimension));
	}

	private static <T> Set<T> plus(Set<T> set, T value) {
		Set<T> updated = new HashSet<>(set);
		updated.add(value);
		return updated;
	}
}
