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
				output.accept(FracturiaBlocks.DUSK_ECHORITE);
				output.accept(FracturiaBlocks.EMBERSOIL);
				output.accept(FracturiaBlocks.PALESILT);
				output.accept(FracturiaBlocks.HUSKDUST);
				output.accept(FracturiaBlocks.ICHOR_CRUST);
				output.accept(FracturiaBlocks.MUTED_GRAVEL);
				output.accept(FracturiaBlocks.TIDESTONE);
				output.accept(FracturiaBlocks.HUMBLER_BONE);
				output.accept(FracturiaBlocks.HUMBLER_COCOON);
				output.accept(FracturiaBlocks.HUMBLER_SHRINE);
				output.accept(FracturiaBlocks.VERMEIL_LEAVES);
				output.accept(FracturiaBlocks.MYCELITE);
				output.accept(FracturiaBlocks.GILDMOSS);
				output.accept(FracturiaBlocks.HUSHMOSS);
				output.accept(FracturiaBlocks.SPORECAP);
				output.accept(FracturiaBlocks.SPORECAP_RIM);
				output.accept(FracturiaBlocks.SOMNOLITH);
				output.accept(FracturiaBlocks.ECHORITE_RESONITE_ORE);
				output.accept(FracturiaBlocks.SOMNOLITH_RESONITE_ORE);
				output.accept(FracturiaBlocks.TIDESTONE_RESONITE_ORE);
				output.accept(FracturiaBlocks.MYCELITE_RESONITE_ORE);
				output.accept(FracturiaItems.RAW_RESONITE);
				output.accept(FracturiaItems.RESONITE_INGOT);
				output.accept(FracturiaItems.RESONITE_SWORD);
				output.accept(FracturiaItems.RESONITE_SPEAR);
				output.accept(FracturiaItems.RESONITE_AXE);
				output.accept(FracturiaItems.RESONITE_PICKAXE);
				output.accept(FracturiaItems.RESONITE_SHOVEL);
				output.accept(FracturiaItems.RESONITE_HOE);
				output.accept(FracturiaItems.RESONITE_HELMET);
				output.accept(FracturiaItems.RESONITE_CHESTPLATE);
				output.accept(FracturiaItems.RESONITE_LEGGINGS);
				output.accept(FracturiaItems.RESONITE_BOOTS);
				output.accept(FracturiaBlocks.ECHORITE_SIFTITE_ORE);
				output.accept(FracturiaBlocks.SOMNOLITH_SIFTITE_ORE);
				output.accept(FracturiaBlocks.TIDESTONE_SIFTITE_ORE);
				output.accept(FracturiaBlocks.MYCELITE_SIFTITE_ORE);
				output.accept(FracturiaItems.SIFTITE_SHARD);
				output.accept(FracturiaBlocks.SOUL_FORGE);
				output.accept(FracturiaItems.SIFTITE_SWORD);
				output.accept(FracturiaItems.SIFTITE_SPEAR);
				output.accept(FracturiaItems.SIFTITE_AXE);
				output.accept(FracturiaItems.SIFTITE_PICKAXE);
				output.accept(FracturiaItems.SIFTITE_SHOVEL);
				output.accept(FracturiaItems.SIFTITE_HOE);
				output.accept(FracturiaItems.SIFTITE_HELMET);
				output.accept(FracturiaItems.SIFTITE_CHESTPLATE);
				output.accept(FracturiaItems.SIFTITE_LEGGINGS);
				output.accept(FracturiaItems.SIFTITE_BOOTS);
				output.accept(FracturiaItems.SIFTER_NECTAR);
				output.accept(FracturiaItems.NECTAR_FLASK);
				output.accept(FracturiaItems.HUMBLER_CHITIN);
				output.accept(FracturiaItems.CHITIN_BALM);
				output.accept(FracturiaItems.SCULKER_CLAW);
				output.accept(FracturiaItems.HARMONIZER_HEART);
				output.accept(FracturiaItems.BURROWER_HEART);
				output.accept(FracturiaItems.WARDEN_HEART);
				output.accept(FracturiaItems.IMAGO_HEART);
				output.accept(FracturiaItems.MONARCH_HEART);
				output.accept(FracturiaItems.IMAGO_CARAPACE);
				output.accept(FracturiaItems.MONARCH_PLUME);
				output.accept(FracturiaItems.ICHOR_BUCKET);
				output.accept(FracturiaItems.WILD_ECHO_GOLEM_SPAWN_EGG);
				output.accept(FracturiaItems.SINGER_SPAWN_EGG);
				output.accept(FracturiaItems.SEEDLING_SPAWN_EGG);
				output.accept(FracturiaItems.POLLINATOR_SPAWN_EGG);
				output.accept(FracturiaItems.NESTER_SPAWN_EGG);
				output.accept(FracturiaItems.SENTINEL_SPAWN_EGG);
				output.accept(FracturiaItems.SPROUT_SPAWN_EGG);
				output.accept(FracturiaItems.HARMONIZER_SPAWN_EGG);
				output.accept(FracturiaItems.HUMBLER_MITE_SPAWN_EGG);
				output.accept(FracturiaItems.HUMBLER_GRUB_SPAWN_EGG);
				output.accept(FracturiaItems.HUMBLER_NYMPH_SPAWN_EGG);
				output.accept(FracturiaItems.HUMBLER_BURROWER_SPAWN_EGG);
				output.accept(FracturiaItems.HUMBLER_IMAGO_SPAWN_EGG);
				output.accept(FracturiaItems.TRAPPER_SPAWN_EGG);
				output.accept(FracturiaItems.HUNTER_SPAWN_EGG);
				output.accept(FracturiaItems.SCAVENGER_SPAWN_EGG);
				output.accept(FracturiaItems.STALKER_SPAWN_EGG);
				output.accept(FracturiaItems.MONARCH_SPAWN_EGG);
				output.accept(FracturiaBlocks.SOULWILLOW_LOG);
				output.accept(FracturiaBlocks.SOULWILLOW_WOOD);
				output.accept(FracturiaBlocks.STRIPPED_SOULWILLOW_LOG);
				output.accept(FracturiaBlocks.STRIPPED_SOULWILLOW_WOOD);
				output.accept(FracturiaBlocks.SOULWILLOW_PLANKS);
				output.accept(FracturiaBlocks.SOULWILLOW_STAIRS);
				output.accept(FracturiaBlocks.SOULWILLOW_SLAB);
				output.accept(FracturiaBlocks.SOULWILLOW_FENCE);
				output.accept(FracturiaBlocks.SOULWILLOW_FENCE_GATE);
				output.accept(FracturiaBlocks.SOULWILLOW_DOOR);
				output.accept(FracturiaBlocks.SOULWILLOW_TRAPDOOR);
				output.accept(FracturiaBlocks.SOULWILLOW_PRESSURE_PLATE);
				output.accept(FracturiaBlocks.SOULWILLOW_BUTTON);
				output.accept(FracturiaBlocks.SOULWILLOW_SHELF);
				output.accept(FracturiaBlocks.SOULWILLOW_SIGN);
				output.accept(FracturiaBlocks.SOULWILLOW_HANGING_SIGN);
				output.accept(FracturiaItems.SOULWILLOW_BOAT);
				output.accept(FracturiaItems.SOULWILLOW_CHEST_BOAT);
				output.accept(FracturiaBlocks.SOULWILLOW_LEAVES);
				output.accept(FracturiaBlocks.HANGING_SOULWILLOW_LEAVES);
				output.accept(FracturiaBlocks.SOULWILLOW_SAPLING);
				output.accept(FracturiaBlocks.PALE_SOULWILLOW_LOG);
				output.accept(FracturiaBlocks.PALE_SOULWILLOW_WOOD);
				output.accept(FracturiaBlocks.STRIPPED_PALE_SOULWILLOW_LOG);
				output.accept(FracturiaBlocks.STRIPPED_PALE_SOULWILLOW_WOOD);
				output.accept(FracturiaBlocks.PALE_SOULWILLOW_PLANKS);
				output.accept(FracturiaBlocks.PALE_SOULWILLOW_STAIRS);
				output.accept(FracturiaBlocks.PALE_SOULWILLOW_SLAB);
				output.accept(FracturiaBlocks.PALE_SOULWILLOW_FENCE);
				output.accept(FracturiaBlocks.PALE_SOULWILLOW_FENCE_GATE);
				output.accept(FracturiaBlocks.PALE_SOULWILLOW_DOOR);
				output.accept(FracturiaBlocks.PALE_SOULWILLOW_TRAPDOOR);
				output.accept(FracturiaBlocks.PALE_SOULWILLOW_PRESSURE_PLATE);
				output.accept(FracturiaBlocks.PALE_SOULWILLOW_BUTTON);
				output.accept(FracturiaBlocks.PALE_SOULWILLOW_SHELF);
				output.accept(FracturiaBlocks.PALE_SOULWILLOW_SIGN);
				output.accept(FracturiaBlocks.PALE_SOULWILLOW_HANGING_SIGN);
				output.accept(FracturiaItems.PALE_SOULWILLOW_BOAT);
				output.accept(FracturiaItems.PALE_SOULWILLOW_CHEST_BOAT);
				output.accept(FracturiaBlocks.PALE_SOULWILLOW_LEAVES);
				output.accept(FracturiaBlocks.HANGING_PALE_SOULWILLOW_LEAVES);
				output.accept(FracturiaBlocks.PALE_SOULWILLOW_SAPLING);
				output.accept(FracturiaBlocks.MURMURSTALK);
				output.accept(FracturiaBlocks.DREAMBULB);
				output.accept(FracturiaBlocks.VEILLEAF);
				output.accept(FracturiaBlocks.EMBERBLOOM);
				output.accept(FracturiaBlocks.DREAMGRASS);
				output.accept(FracturiaBlocks.CHORAL_GRASS);
				output.accept(FracturiaBlocks.EMBERGRASS);
				output.accept(FracturiaBlocks.SOLFLEAF);
				output.accept(FracturiaBlocks.CHIMEBLOOM);
				output.accept(FracturiaBlocks.WHISPERLET);
				output.accept(FracturiaBlocks.SKYBELL);
				output.accept(FracturiaBlocks.GILDGRASS);
				output.accept(FracturiaBlocks.HUSHFERN);
				output.accept(FracturiaBlocks.ROSEBIT);
				output.accept(FracturiaBlocks.SIFTLOTUS);
				output.accept(FracturiaBlocks.LULLVINE);
				output.accept(FracturiaBlocks.LULLBULB);
				output.accept(FracturiaBlocks.GIANT_MURMURSTALK_STEM);
				output.accept(FracturiaBlocks.GIANT_MURMURSTALK);
				output.accept(FracturiaBlocks.GIANT_DREAMBULB_STEM);
				output.accept(FracturiaBlocks.GIANT_DREAMBULB);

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
