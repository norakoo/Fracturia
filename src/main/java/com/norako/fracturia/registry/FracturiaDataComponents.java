package com.norako.fracturia.registry;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.dimension.sift.item.SiftiteTuning;
import java.util.function.UnaryOperator;
import net.fabricmc.fabric.api.item.v1.ItemComponentTooltipProviderRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * Les données que Fracturia range dans les objets, par dimension.
 */
public final class FracturiaDataComponents {
	// ===== THE SIFT =====

	/** L'accord d'une pièce en Siftite. Absent tant qu'elle n'a pas été accordée. */
	public static final DataComponentType<SiftiteTuning> SIFTITE_TUNING = register("siftite_tuning",
		builder -> builder.persistent(SiftiteTuning.CODEC).networkSynchronized(SiftiteTuning.STREAM_CODEC));

	private FracturiaDataComponents() {
	}

	private static <T> DataComponentType<T> register(String name, UnaryOperator<DataComponentType.Builder<T>> builder) {
		return Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Fracturia.id(name), builder.apply(DataComponentType.builder()).build());
	}

	/** Enregistre les données, et celles qui s'écrivent dans l'infobulle. */
	public static void register() {
		ItemComponentTooltipProviderRegistry.addFirst(SIFTITE_TUNING);
	}
}
