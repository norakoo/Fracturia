package com.norako.fracturia.client.firmament.dimension;

import com.norako.fracturia.Fracturia;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Une planète de l'onglet Dimensions : la dimension qu'elle représente, son apparence et son orbite.
 *
 * @param dimension   identifiant de la dimension dans le jeu (celui que la progression retient)
 * @param key         clé de traduction : {@code firmament.fracturia.dimension.<key>} et {@code .description}
 * @param size        taille par rapport à la planète centrale (1 = même taille)
 * @param orbit       rayon de l'orbite par rapport à l'orbite la plus grande (0 = au centre)
 * @param orbitSpeed  vitesse de rotation, en radians par seconde
 * @param startAngle  position de départ sur l'orbite, en radians
 * @param glowColor   couleur du halo (son « atmosphère »)
 * @param alwaysKnown connue d'office (le monde où le joueur commence)
 */
public record FirmamentPlanet(Identifier dimension, String key, CubeStyle style, float size, float orbit, float orbitSpeed, float startAngle, int glowColor, boolean alwaysKnown) {
	private static final int GRASS_TINT = 0x91BD59;

	public static final FirmamentPlanet OVERWORLD = new FirmamentPlanet(Identifier.withDefaultNamespace("overworld"), "overworld",
		new CubeStyle(CubeStyle.block("grass_block_top"), 16, GRASS_TINT, CubeStyle.block("grass_block_side"), 16, 0xFFFFFF,
			CubeStyle.block("grass_block_side_overlay"), GRASS_TINT),
		1.0f, 0.0f, 0.0f, 0.0f, 0x6FC3FF, true);
	public static final FirmamentPlanet NETHER = new FirmamentPlanet(Identifier.withDefaultNamespace("the_nether"), "the_nether",
		CubeStyle.of("crimson_nylium", "crimson_nylium_side"), 0.56f, 0.56f, 0.20f, 0.5f, 0xFF5A2A, false);
	public static final FirmamentPlanet END = new FirmamentPlanet(Identifier.withDefaultNamespace("the_end"), "the_end",
		CubeStyle.uniform("end_stone", 16), 0.54f, 0.78f, 0.14f, 2.6f, 0xC9B6FF, false);
	public static final FirmamentPlanet THE_SIFT = new FirmamentPlanet(Fracturia.id("the_sift"), "the_sift",
		CubeStyle.uniform("sculk", 64), 0.6f, 1.0f, 0.10f, 4.4f, 0x22C7C7, false);

	/** Les quatre dimensions de l'onglet, la planète centrale en premier. */
	public static final List<FirmamentPlanet> ALL = List.of(OVERWORLD, NETHER, END, THE_SIFT);

	public Component name() {
		return Component.translatable("firmament.fracturia.dimension." + key);
	}

	public Component description() {
		return Component.translatable("firmament.fracturia.dimension." + key + ".description");
	}
}
