package com.norako.fracturia.registry;

import com.norako.fracturia.Fracturia;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

/**
 * Onglet du mode créatif regroupant tout le contenu de Fracturia.
 */
public final class FracturiaCreativeTabs {
	public static final CreativeModeTab MAIN = Registry.register(
		BuiltInRegistries.CREATIVE_MODE_TAB,
		Fracturia.id("main"),
		FabricCreativeModeTab.builder()
			.title(Component.translatable("itemGroup.fracturia.main"))
			.icon(() -> new ItemStack(FracturiaItems.DEBUG_TOOL))
			.displayItems((parameters, output) -> {
				output.accept(FracturiaItems.DEBUG_TOOL);
				output.accept(FracturiaBlocks.SONOROUS_DEEPSLATE);
				output.accept(FracturiaBlocks.SOUL_NOTE_BLOCK);
			})
			.build()
	);

	private FracturiaCreativeTabs() {
	}

	public static void register() {
	}
}
