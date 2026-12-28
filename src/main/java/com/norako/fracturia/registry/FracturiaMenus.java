package com.norako.fracturia.registry;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.dimension.sift.forge.SoulForgeMenu;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

/**
 * Les menus de Fracturia (ce qu'on ouvre en cliquant sur un bloc), rangés par dimension.
 */
public final class FracturiaMenus {
	// ===== THE SIFT =====

	public static final MenuType<SoulForgeMenu> SOUL_FORGE = register("soul_forge", SoulForgeMenu::new);

	private FracturiaMenus() {
	}

	private static <T extends AbstractContainerMenu> MenuType<T> register(String name, MenuType.MenuSupplier<T> factory) {
		return Registry.register(BuiltInRegistries.MENU, Fracturia.id(name), new MenuType<>(factory, FeatureFlags.VANILLA_SET));
	}

	/** Force le chargement de la classe, donc l'enregistrement des menus. */
	public static void register() {
	}
}
