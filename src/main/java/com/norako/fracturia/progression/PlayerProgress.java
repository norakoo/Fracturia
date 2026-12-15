package com.norako.fracturia.progression;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.norako.fracturia.lore.CelestialExecutor;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Progression d'un joueur dans Fracturia. Pour l'instant : les Exécuteurs Célestes qu'il a vaincus.
 * Immuable : chaque changement renvoie une nouvelle instance.
 */
public record PlayerProgress(Set<CelestialExecutor> defeatedExecutors) {
	public static final PlayerProgress EMPTY = new PlayerProgress(Set.of());

	private static final Codec<CelestialExecutor> EXECUTOR_CODEC = Codec.STRING.comapFlatMap(
		id -> Arrays.stream(CelestialExecutor.values())
			.filter(executor -> executor.id().equals(id))
			.findFirst()
			.map(DataResult::success)
			.orElseGet(() -> DataResult.error(() -> "Exécuteur Céleste inconnu : " + id)),
		CelestialExecutor::id
	);

	public static final Codec<PlayerProgress> CODEC = EXECUTOR_CODEC.listOf()
		.<Set<CelestialExecutor>>xmap(Set::copyOf, List::copyOf)
		.fieldOf("defeated_executors")
		.xmap(PlayerProgress::new, PlayerProgress::defeatedExecutors)
		.codec();

	public PlayerProgress {
		defeatedExecutors = Set.copyOf(defeatedExecutors);
	}

	public boolean hasDefeated(CelestialExecutor executor) {
		return defeatedExecutors.contains(executor);
	}

	public PlayerProgress withDefeated(CelestialExecutor executor) {
		Set<CelestialExecutor> updated = new HashSet<>(defeatedExecutors);
		updated.add(executor);
		return new PlayerProgress(updated);
	}
}
