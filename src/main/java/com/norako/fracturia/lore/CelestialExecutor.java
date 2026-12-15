package com.norako.fracturia.lore;

/**
 * Les neuf Exécuteurs Célestes, tels que définis par la documentation officielle de Fracturia.
 *
 * <p>Il en existe exactement neuf. N'en ajouter aucun sans validation de Norako_.
 * Le rang exprime la puissance dans le lore (1 = le plus puissant), pas un multiplicateur de statistiques.
 * La version majeure qui introduit chaque Exécuteur suit l'ordre inverse du rang.
 *
 * <p>Ce type décrit des entités. Les dimensions sont décrites à part, dans {@link FracturiaDimension}.
 */
public enum CelestialExecutor {
	XYLO("xylo", 1, "Divinité et création", "Xylo the God"),
	ZYPHARE("zyphare", 2, "Sculk et corruption", "Zyphare the Sculk"),
	VELIE("velie", 3, "Nature", "Nature of Velie"),
	STELLARO("stellaro", 4, "Océan", "Stellaro the King"),
	LUMINA("lumina", 5, "Lumière", "Light of Lumina"),
	IRIDIR("iridir", 6, "Feu et chaleur", "Ignition of Iridir"),
	ICEIYNA("iceiyna", 7, "Glace, froid et blizzards", "Blizzard of Iceiyna"),
	BIRUNE("birune", 8, null, "Birune's Reign"),
	ARKONIE("arkonie", 9, null, "Rise of Arkonie");

	public static final int COUNT = 9;

	private final String id;
	private final int rank;
	private final String domain;
	private final String updateName;

	CelestialExecutor(String id, int rank, String domain, String updateName) {
		this.id = id;
		this.rank = rank;
		this.domain = domain;
		this.updateName = updateName;
	}

	public String id() {
		return id;
	}

	/** Rang officiel, de 1 (Xylo) à 9 (Arkonie). */
	public int rank() {
		return rank;
	}

	/** Domaine principal, ou {@code null} tant qu'il est « à préciser ». */
	public String domain() {
		return domain;
	}

	/** Version majeure de Fracturia consacrée à cet Exécuteur (1 pour Arkonie, 9 pour Xylo). */
	public int majorVersion() {
		return COUNT + 1 - rank;
	}

	/** Nom officiel de la mise à jour consacrée à cet Exécuteur. */
	public String updateName() {
		return updateName;
	}

	/** Xylo a créé les huit autres Exécuteurs, et s'est créé lui-même. */
	public CelestialExecutor creator() {
		return XYLO;
	}
}
