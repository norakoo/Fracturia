package com.norako.fracturia.registry;

import com.norako.fracturia.Fracturia;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.ARGB;
import net.minecraft.world.attribute.AttributeRange;
import net.minecraft.world.attribute.AttributeTypes;
import net.minecraft.world.attribute.EnvironmentAttribute;
import org.joml.Vector4fc;

/**
 * Réglages d'ambiance ajoutés au jeu. Une dimension, un biome ou une marée peut leur donner une valeur
 * dans ses fichiers JSON. À zéro, rien ne s'affiche.
 */
public final class FracturiaEnvironmentAttributes {
	// ===== THE SIFT =====
	/** Force des aurores, de 0 à 1. */
	public static final EnvironmentAttribute<Float> AURORA_BRIGHTNESS = register("visual/aurora_brightness",
		EnvironmentAttribute.builder(AttributeTypes.FLOAT).defaultValue(0.0F).valueRange(AttributeRange.UNIT_FLOAT).spatiallyInterpolated().syncable());
	/** Couleur et opacité des voiles irisés du ciel. */
	public static final EnvironmentAttribute<Vector4fc> VEIL_COLOR = register("visual/veil_color",
		EnvironmentAttribute.builder(AttributeTypes.ARGB_COLOR).defaultValue(ARGB.vector4fFromARGB32(0)).spatiallyInterpolated().syncable());
	/** Couleur et opacité de la brume au fond des gouffres. */
	public static final EnvironmentAttribute<Vector4fc> CHASM_MIST_COLOR = register("visual/chasm_mist_color",
		EnvironmentAttribute.builder(AttributeTypes.ARGB_COLOR).defaultValue(ARGB.vector4fFromARGB32(0)).spatiallyInterpolated().syncable());
	/** Hauteur où cette brume commence. */
	public static final EnvironmentAttribute<Float> CHASM_MIST_TOP = register("visual/chasm_mist_top",
		EnvironmentAttribute.builder(AttributeTypes.FLOAT).defaultValue(46.0F).spatiallyInterpolated().syncable());
	/** Vrai pendant l'Endurance : les rideaux des Saulâmes s'éveillent. */
	public static final EnvironmentAttribute<Boolean> SOULS_AWAKE = register("gameplay/souls_awake",
		EnvironmentAttribute.builder(AttributeTypes.BOOLEAN).defaultValue(false));

	private FracturiaEnvironmentAttributes() {
	}

	/** Charge la classe, donc enregistre les réglages. */
	public static void register() {
	}

	private static <T> EnvironmentAttribute<T> register(String name, EnvironmentAttribute.Builder<T> builder) {
		return Registry.register(BuiltInRegistries.ENVIRONMENT_ATTRIBUTE, Fracturia.id(name), builder.build());
	}
}
