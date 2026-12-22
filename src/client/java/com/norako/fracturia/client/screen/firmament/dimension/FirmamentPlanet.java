package com.norako.fracturia.client.screen.firmament.dimension;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.lore.FracturiaDimension;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Une planète du Firmament : la dimension qu'elle représente, son apparence et son orbite.
 *
 * @param dimension   identifiant de la dimension dans le jeu (celui que la progression retient)
 * @param key         clé de traduction ({@code firmament.fracturia.dimension.<key>} et {@code .description})
 * @param style       textures de la planète ({@code textures/gui/firmament/planets/<key>/})
 * @param size        taille par rapport à la planète centrale (1 = même taille)
 * @param orbit       rayon de l'orbite par rapport à l'orbite la plus grande (0 = au centre)
 * @param orbitSpeed  vitesse de rotation, en radians par seconde
 * @param startAngle  position de départ sur l'orbite, en radians
 * @param glowColor   couleur du halo (son « atmosphère »)
 * @param alwaysKnown connue d'office (le monde où le joueur commence, la Fracture)
 * @param sealed      visible mais inaccessible pour l'instant
 */
public record FirmamentPlanet(Identifier dimension, String key, CubeStyle style, float size, float orbit, float orbitSpeed, float startAngle,
	int glowColor, boolean alwaysKnown, boolean sealed) {
	private static final float THIRD = (float) (Math.PI * 2.0 / 3.0);

	// Les dimensions « vanilla » : l'Overworld au centre, le Nether, l'End et le Sift autour.
	public static final FirmamentPlanet OVERWORLD = vanilla(Identifier.withDefaultNamespace("overworld"), "overworld", 1.0f, 0.0f, 0.0f, 0.0f, 0x6FC3FF, true);
	public static final FirmamentPlanet NETHER = vanilla(Identifier.withDefaultNamespace("the_nether"), "the_nether", 0.56f, 0.56f, 0.20f, 0.5f, 0xFF5A2A, false);
	public static final FirmamentPlanet END = vanilla(Identifier.withDefaultNamespace("the_end"), "the_end", 0.54f, 0.78f, 0.14f, 2.6f, 0xC9B6FF, false);
	public static final FirmamentPlanet THE_SIFT = vanilla(Fracturia.id(FracturiaDimension.THE_SIFT.id()), "the_sift", 0.6f, 1.0f, 0.10f, 4.4f, 0xFF7A3A, false);

	/** Les quatre dimensions de la première vue, la planète centrale en premier. */
	public static final List<FirmamentPlanet> VANILLA = List.of(OVERWORLD, NETHER, END, THE_SIFT);

	// Derrière la fracture : la Fracture au centre (inaccessible), les neuf dimensions célestes autour,
	// sur trois orbites, dans l'ordre des versions de Fracturia.
	public static final FirmamentPlanet FRACTURIA = new FirmamentPlanet(Fracturia.id("fracturia"), "fracturia", CubeStyle.planet("fracturia"),
		1.0f, 0.0f, 0.0f, 0.0f, 0xB07CFF, true, true);

	public static final List<FirmamentPlanet> FRACTURE = List.of(
		FRACTURIA,
		celestial(FracturiaDimension.ARKONIA, 0.42f, 0.5f, 0.16f, 0.3f, 0x9A6BE0),
		celestial(FracturiaDimension.BIRUNIA, 0.42f, 0.5f, 0.16f, 0.3f + THIRD, 0x3A8FD0),
		celestial(FracturiaDimension.ICEOLIA, 0.42f, 0.5f, 0.16f, 0.3f + 2 * THIRD, 0xBFE8FF),
		celestial(FracturiaDimension.IRIDIA, 0.44f, 0.75f, 0.11f, 1.2f, 0xFF7A2A),
		celestial(FracturiaDimension.LUMINIA, 0.44f, 0.75f, 0.11f, 1.2f + THIRD, 0xFFF0B0),
		celestial(FracturiaDimension.STELLARIA, 0.44f, 0.75f, 0.11f, 1.2f + 2 * THIRD, 0xD8B84A),
		celestial(FracturiaDimension.VELIA, 0.46f, 1.0f, 0.075f, 0.6f, 0x6AA84A),
		celestial(FracturiaDimension.ZYPHIA, 0.46f, 1.0f, 0.075f, 0.6f + THIRD, 0x22C7C7),
		celestial(FracturiaDimension.XYLOGIA, 0.46f, 1.0f, 0.075f, 0.6f + 2 * THIRD, 0xF0A0C8)
	);

	private static FirmamentPlanet vanilla(Identifier dimension, String key, float size, float orbit, float speed, float angle, int glow, boolean known) {
		return new FirmamentPlanet(dimension, key, CubeStyle.planet(key), size, orbit, speed, angle, glow, known, false);
	}

	private static FirmamentPlanet celestial(FracturiaDimension dimension, float size, float orbit, float speed, float angle, int glow) {
		return new FirmamentPlanet(Fracturia.id(dimension.id()), dimension.id(), CubeStyle.planet(dimension.id()), size, orbit, speed, angle, glow, false, false);
	}

	public Component name() {
		return Component.translatable("firmament.fracturia.dimension." + key);
	}

	public Component description() {
		return Component.translatable("firmament.fracturia.dimension." + key + ".description");
	}
}
