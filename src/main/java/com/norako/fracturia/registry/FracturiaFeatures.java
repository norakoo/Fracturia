package com.norako.fracturia.registry;

import com.mojang.serialization.MapCodec;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.dimension.sift.worldgen.SiftArchFeature;
import com.norako.fracturia.dimension.sift.worldgen.SiftBasinFeature;
import com.norako.fracturia.dimension.sift.worldgen.SiftBonesFeature;
import com.norako.fracturia.dimension.sift.worldgen.SiftCraterFeature;
import com.norako.fracturia.dimension.sift.worldgen.SiftFloatingRockFeature;
import com.norako.fracturia.dimension.sift.worldgen.SiftHallEdgesFeature;
import com.norako.fracturia.dimension.sift.worldgen.SiftHallPitFeature;
import com.norako.fracturia.dimension.sift.worldgen.SiftHallPoolFeature;
import com.norako.fracturia.dimension.sift.worldgen.SiftLipsFeature;
import com.norako.fracturia.dimension.sift.worldgen.SiftMesaFeature;
import com.norako.fracturia.dimension.sift.worldgen.SiftMushroomFeature;
import com.norako.fracturia.dimension.sift.worldgen.SiftOutcropFeature;
import com.norako.fracturia.dimension.sift.worldgen.SiftPillarFeature;
import com.norako.fracturia.dimension.sift.worldgen.SiftPondsFeature;
import com.norako.fracturia.dimension.sift.worldgen.SiftSculkFeature;
import com.norako.fracturia.dimension.sift.worldgen.SoulwillowFeature;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * Registre des formes ajoutées à la génération du monde, rangées par dimension.
 * Leurs réglages sont dans data/fracturia/worldgen/feature.
 */
public final class FracturiaFeatures {
	private FracturiaFeatures() {
	}

	public static void register() {
		// ===== COMMUN =====

		// ===== OVERWORLD =====

		// ===== NETHER =====

		// ===== END =====

		// ===== THE SIFT =====
		register("sift_pillar", SiftPillarFeature.CODEC);
		register("sift_arch", SiftArchFeature.CODEC);
		register("sift_floating_rock", SiftFloatingRockFeature.CODEC);
		register("sift_basin", SiftBasinFeature.CODEC);
		register("sift_mesa", SiftMesaFeature.CODEC);
		register("sift_lips", SiftLipsFeature.CODEC);
		register("sift_outcrop", SiftOutcropFeature.CODEC);
		register("sift_bones", SiftBonesFeature.CODEC);
		register("sift_crater", SiftCraterFeature.CODEC);
		register("sift_ponds", SiftPondsFeature.CODEC);
		register("sift_mushroom", SiftMushroomFeature.CODEC);
		register("sift_hall_edges", SiftHallEdgesFeature.CODEC);
		register("sift_hall_pit", SiftHallPitFeature.CODEC);
		register("sift_hall_pool", SiftHallPoolFeature.CODEC);
		register("sift_sculk", SiftSculkFeature.CODEC);
		register("soulwillow", SoulwillowFeature.CODEC);

		// ===== ARKONIA =====

		// ===== BIRUNIA =====

		// ===== ICEOLIA =====

		// ===== IRIDIA =====

		// ===== LUMINIA =====

		// ===== STELLARIA =====

		// ===== VELIA =====

		// ===== ZYPHIA =====

		// ===== XYLOGIA =====
	}

	private static void register(String name, MapCodec<? extends Feature> codec) {
		Registry.register(BuiltInRegistries.FEATURE_TYPE, Fracturia.id(name), codec);
	}
}
