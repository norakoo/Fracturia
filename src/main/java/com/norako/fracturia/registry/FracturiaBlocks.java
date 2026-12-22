package com.norako.fracturia.registry;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.block.SiftMembraneBlock;
import com.norako.fracturia.block.SonorousDeepslateBlock;
import com.norako.fracturia.block.SoulNoteBlock;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * Registre des blocs de Fracturia. Chaque bloc reçoit aussi son objet, sauf la membrane.
 */
public final class FracturiaBlocks {
	/** Aussi solide que le cadre du portail, et sans butin : casser l'autel bloquerait le rituel. */
	public static final Block SONOROUS_DEEPSLATE = register("sonorous_deepslate", SonorousDeepslateBlock::new,
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.DEEPSLATE)
			.sound(SoundType.SCULK)
			.strength(55.0F, 1200.0F)
			.pushReaction(PushReaction.IMMOVEABLE)
			.noLootTable(),
		new Item.Properties());

	/** Se pose seulement sur une ardoise sonore allumée. Son objet ne brûle pas : il y a du feu près de l'autel. */
	public static final Block SOUL_NOTE_BLOCK = register("soul_note_block", SoulNoteBlock::new,
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD)
			.sound(SoundType.WOOD)
			.strength(0.8F)
			.pushReaction(PushReaction.IMMOVEABLE),
		new Item.Properties().fireResistant());

	/** Remplit le cadre du portail. Incassable, et sans objet. */
	public static final SiftMembraneBlock SIFT_MEMBRANE = registerWithoutItem("sift_membrane", SiftMembraneBlock::new,
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_CYAN)
			.sound(SoundType.SCULK)
			.noCollision()
			.strength(-1.0F, 3600000.0F)
			.lightLevel(state -> 11)
			.pushReaction(PushReaction.IMMOVEABLE)
			.noLootTable());

	private FracturiaBlocks() {
	}

	private static <T extends Block> T register(String name, Function<BlockBehaviour.Properties, T> factory,
		BlockBehaviour.Properties properties, Item.Properties itemProperties) {
		T block = registerWithoutItem(name, factory, properties);
		FracturiaItems.register(name, finalProperties -> new BlockItem(block, finalProperties), itemProperties.useBlockDescriptionPrefix());
		return block;
	}

	private static <T extends Block> T registerWithoutItem(String name, Function<BlockBehaviour.Properties, T> factory,
		BlockBehaviour.Properties properties) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Fracturia.id(name));
		return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
	}

	/** Force le chargement de la classe, donc l'enregistrement des blocs. */
	public static void register() {
	}
}
