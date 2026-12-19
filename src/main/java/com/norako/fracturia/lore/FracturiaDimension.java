package com.norako.fracturia.lore;

import java.util.Optional;

/**
 * Les dimensions et lieux dimensionnels propres à Fracturia.
 *
 * <p>Une dimension n'est jamais une entité. L'Exécuteur associé à une dimension
 * n'en est pas forcément le créateur : les deux informations sont séparées.
 * Un champ {@code null} signifie « à préciser » dans la documentation officielle : ne pas le deviner.
 *
 * <p>The Sift est à part. Les neuf autres sont les dimensions célestes, chacune liée à un
 * Exécuteur Céleste (liste donnée par Norako_ le 2026-12-19).
 */
public enum FracturiaDimension {
	THE_SIFT("the_sift", null, null, 1),
	ARKONIA("arkonia", CelestialExecutor.ARKONIE, null, 1),
	BIRUNIA("birunia", CelestialExecutor.BIRUNE, null, 2),
	ICEOLIA("iceolia", CelestialExecutor.ICEIYNA, null, 3),
	IRIDIA("iridia", CelestialExecutor.IRIDIR, null, 4),
	LUMINIA("luminia", CelestialExecutor.LUMINA, null, 5),
	STELLARIA("stellaria", CelestialExecutor.STELLARO, null, 6),
	VELIA("velia", CelestialExecutor.VELIE, CelestialExecutor.VELIE, 7),
	ZYPHIA("zyphia", CelestialExecutor.ZYPHARE, CelestialExecutor.XYLO, 8),
	XYLOGIA("xylogia", CelestialExecutor.XYLO, null, 9);

	private final String id;
	private final CelestialExecutor associatedExecutor;
	private final CelestialExecutor creator;
	private final int introducedIn;

	FracturiaDimension(String id, CelestialExecutor associatedExecutor, CelestialExecutor creator, int introducedIn) {
		this.id = id;
		this.associatedExecutor = associatedExecutor;
		this.creator = creator;
		this.introducedIn = introducedIn;
	}

	public String id() {
		return id;
	}

	public Optional<CelestialExecutor> associatedExecutor() {
		return Optional.ofNullable(associatedExecutor);
	}

	/** Les neuf dimensions célestes sont liées à un Exécuteur ; The Sift ne l'est pas. */
	public boolean isCelestial() {
		return associatedExecutor != null;
	}

	/** Créateur de la dimension, vide tant qu'il est « à préciser ». */
	public Optional<CelestialExecutor> creator() {
		return Optional.ofNullable(creator);
	}

	/** Version majeure de Fracturia qui introduit la dimension. */
	public int introducedIn() {
		return introducedIn;
	}
}
