package com.norako.fracturia.registry;

import com.norako.fracturia.Fracturia;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

/**
 * Registre des objets de Fracturia, rangés par dimension. Les objets des blocs viennent de {@link FracturiaBlocks}.
 */
public final class FracturiaItems {
	// ===== COMMUN =====

	/** Objet de test du jalon J0. Il sera retiré quand le vrai contenu arrivera. */
	public static final Item DEBUG_TOOL = register("debug_tool", Item::new, new Item.Properties().stacksTo(1));

	// ===== OVERWORLD =====

	// ===== NETHER =====

	// ===== END =====

	// ===== THE SIFT =====

	/** Matière tirée du minerai de Siftite. */
	public static final Item SIFTITE_SHARD = register("siftite_shard", Item::new, new Item.Properties());

	// ===== ARKONIA =====

	// ===== BIRUNIA =====

	// ===== ICEOLIA =====

	// ===== IRIDIA =====

	// ===== LUMINIA =====

	// ===== STELLARIA =====

	// ===== VELIA =====

	// ===== ZYPHIA =====

	// ===== XYLOGIA =====

	private FracturiaItems() {
	}

	public static <T extends Item> T register(String name, Function<Item.Properties, T> factory, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Fracturia.id(name));
		T item = factory.apply(properties.setId(key));
		return Registry.register(BuiltInRegistries.ITEM, key, item);
	}

	/** Force le chargement de la classe, donc l'enregistrement des objets. */
	public static void register() {
	}
}
