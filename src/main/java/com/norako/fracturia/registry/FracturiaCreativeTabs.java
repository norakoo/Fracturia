package com.norako.fracturia.registry;

import com.norako.fracturia.Fracturia;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

/**
 * Onglet du mode créatif regroupant tout le contenu de Fracturia, rangé par dimension.
 */
public final class FracturiaCreativeTabs {
	public static final CreativeModeTab MAIN = Registry.register(
		BuiltInRegistries.CREATIVE_MODE_TAB,
		Fracturia.id("main"),
		FabricCreativeModeTab.builder()
			.title(Component.translatable("itemGroup.fracturia.main"))
			.icon(() -> new ItemStack(FracturiaItems.DEBUG_TOOL))
			.displayItems((parameters, output) -> {
				// ===== COMMUN =====
				output.accept(FracturiaItems.DEBUG_TOOL);

				// ===== OVERWORLD =====

				// ===== NETHER =====

				// ===== END =====

				// ===== THE SIFT =====
				output.accept(FracturiaBlocks.SONOROUS_DEEPSLATE);
				output.accept(FracturiaBlocks.SOUL_NOTE_BLOCK);
				output.accept(FracturiaBlocks.DREAMMOSS);
				output.accept(FracturiaBlocks.ECHORITE);
				output.accept(FracturiaBlocks.SOMNOLITH);
				output.accept(FracturiaBlocks.ECHORITE_SIFTITE_ORE);
				output.accept(FracturiaBlocks.SOMNOLITH_SIFTITE_ORE);
				output.accept(FracturiaItems.SIFTITE_SHARD);
				output.accept(FracturiaBlocks.SOULWILLOW_LOG);
				output.accept(FracturiaBlocks.SOULWILLOW_WOOD);
				output.accept(FracturiaBlocks.STRIPPED_SOULWILLOW_LOG);
				output.accept(FracturiaBlocks.STRIPPED_SOULWILLOW_WOOD);
				output.accept(FracturiaBlocks.SOULWILLOW_PLANKS);
				output.accept(FracturiaBlocks.SOULWILLOW_LEAVES);
				output.accept(FracturiaBlocks.HANGING_SOULWILLOW_LEAVES);
				output.accept(FracturiaBlocks.SOULWILLOW_SAPLING);

				// ===== ARKONIA =====

				// ===== BIRUNIA =====

				// ===== ICEOLIA =====

				// ===== IRIDIA =====

				// ===== LUMINIA =====

				// ===== STELLARIA =====

				// ===== VELIA =====

				// ===== ZYPHIA =====

				// ===== XYLOGIA =====
			})
			.build()
	);

	private FracturiaCreativeTabs() {
	}

	public static void register() {
	}
}
