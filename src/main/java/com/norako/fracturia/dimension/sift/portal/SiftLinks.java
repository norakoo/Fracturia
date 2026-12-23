package com.norako.fracturia.dimension.sift.portal;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.norako.fracturia.Fracturia;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Quelle Ancient City mène à quelle tête de Warden du Sift. Sauvegardé avec l'Overworld.
 */
final class SiftLinks extends SavedData {
	record Route(SiftGate city, SiftGate sift) {
		private static final Codec<Route> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			SiftGate.CODEC.fieldOf("city").forGetter(Route::city),
			SiftGate.CODEC.fieldOf("sift").forGetter(Route::sift)
		).apply(instance, Route::new));
	}

	private static final Codec<SiftLinks> CODEC = Route.CODEC.listOf()
		.xmap(SiftLinks::new, links -> links.links)
		.fieldOf("links").codec();
	private static final SavedDataType<SiftLinks> TYPE =
		new SavedDataType<>(Fracturia.id("sift_links"), SiftLinks::new, CODEC, null);

	private final List<Route> links;

	private SiftLinks() {
		this(List.of());
	}

	private SiftLinks(List<Route> links) {
		this.links = new ArrayList<>(links);
	}

	static SiftLinks get(ServerLevel overworld) {
		return overworld.getDataStorage().computeIfAbsent(TYPE);
	}

	Optional<Route> fromCity(BlockPos membrane) {
		return this.links.stream().filter(link -> link.city().contains(membrane)).findFirst();
	}

	Optional<Route> fromSift(BlockPos membrane) {
		return this.links.stream().filter(link -> link.sift().contains(membrane)).findFirst();
	}

	/** Toutes les têtes déjà dressées. */
	List<SiftGate> siftGates() {
		return this.links.stream().map(Route::sift).toList();
	}

	void add(Route link) {
		this.links.add(link);
		setDirty();
	}

	void remove(Route link) {
		this.links.remove(link);
		setDirty();
	}
}
