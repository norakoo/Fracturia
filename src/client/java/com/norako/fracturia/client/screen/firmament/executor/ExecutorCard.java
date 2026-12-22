package com.norako.fracturia.client.screen.firmament.executor;

import com.norako.fracturia.lore.CelestialExecutor;
import com.norako.fracturia.lore.FracturiaDimension;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.chat.Component;

/**
 * Une carte de l'onglet Exécuteurs Célestes : l'Exécuteur, sa couleur et sa dimension.
 *
 * @param color couleur de l'Exécuteur (halo et silhouette), reprise de celle de sa dimension
 */
public record ExecutorCard(CelestialExecutor executor, int color, Optional<FracturiaDimension> dimension) {
	/** Les neuf cartes, du rang 9 (Arkonie, Fracturia 1.0) au rang 1 (Xylo). */
	public static final List<ExecutorCard> ALL = Arrays.stream(CelestialExecutor.values())
		.sorted(Comparator.comparingInt(CelestialExecutor::rank).reversed())
		.map(executor -> new ExecutorCard(executor, colorOf(executor), dimensionOf(executor)))
		.toList();

	public Component name() {
		return Component.translatable("lore.fracturia.executor." + executor.id());
	}

	public Component description() {
		return Component.translatable("firmament.fracturia.executor." + executor.id() + ".description");
	}

	private static Optional<FracturiaDimension> dimensionOf(CelestialExecutor executor) {
		return Arrays.stream(FracturiaDimension.values())
			.filter(dimension -> dimension.associatedExecutor().filter(executor::equals).isPresent())
			.findFirst();
	}

	private static int colorOf(CelestialExecutor executor) {
		return switch (executor) {
			case ARKONIE -> 0x9A6BE0;
			case BIRUNE -> 0x3A8FD0;
			case ICEIYNA -> 0xBFE8FF;
			case IRIDIR -> 0xFF7A2A;
			case LUMINA -> 0xFFF0B0;
			case STELLARO -> 0xD8B84A;
			case VELIE -> 0x6AA84A;
			case ZYPHARE -> 0x22C7C7;
			case XYLO -> 0xF0A0C8;
		};
	}
}
