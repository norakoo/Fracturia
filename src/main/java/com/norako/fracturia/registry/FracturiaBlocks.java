package com.norako.fracturia.registry;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.dimension.sift.block.DreammossBlock;
import com.norako.fracturia.dimension.sift.block.GiantPlantBlock;
import com.norako.fracturia.dimension.sift.block.HangingSoulwillowLeavesBlock;
import com.norako.fracturia.dimension.sift.block.HumblerShrineBlock;
import com.norako.fracturia.dimension.sift.block.LullvineBlock;
import com.norako.fracturia.dimension.sift.block.LuminousPlantBlock;
import com.norako.fracturia.dimension.sift.block.SiftMembraneBlock;
import com.norako.fracturia.dimension.sift.block.SiftPlantBlock;
import com.norako.fracturia.dimension.sift.block.SonorousDeepslateBlock;
import com.norako.fracturia.dimension.sift.block.SoulForgeBlock;
import com.norako.fracturia.dimension.sift.block.SoulNoteBlock;
import com.norako.fracturia.dimension.sift.block.SoulwillowLogBlock;
import com.norako.fracturia.dimension.sift.block.SoulwillowSaplingBlock;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.object.builder.v1.block.type.BlockSetTypeBuilder;
import net.fabricmc.fabric.api.object.builder.v1.block.type.WoodTypeBuilder;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.HangingSignItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CeilingHangingSignBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.ShelfBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.UntintedParticleLeavesBlock;
import net.minecraft.world.level.block.WallHangingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.sounds.AmbientLeavesBlockSoundPlayer;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/**
 * Registre des blocs de Fracturia, rangés par dimension. Chaque bloc reçoit aussi son objet, sauf les membranes.
 */
public final class FracturiaBlocks {
	// ===== COMMUN =====

	// ===== OVERWORLD =====

	// ===== NETHER =====

	// ===== END =====

	// ===== THE SIFT =====

	/** Les éclats de Siftite éclairent un peu autour d'eux. */
	private static final int SIFTITE_LIGHT = 4;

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

	/** La roche rouge du Sift. */
	public static final Block ECHORITE = register("echorite", Block::new,
		stone(MapColor.CRIMSON_NYLIUM, SoundType.TUFF).strength(1.5F, 6.0F), new Item.Properties());

	/** L'herbe du Sift, qui coule sur l'échorite. */
	public static final Block DREAMMOSS = register("dreammoss", DreammossBlock::new,
		stone(MapColor.WARPED_NYLIUM, SoundType.NYLIUM).strength(1.0F, 3.0F).randomTicks(), new Item.Properties());

	/** La roche violette des profondeurs du Sift. */
	public static final Block SOMNOLITH = register("somnolith", Block::new,
		stone(MapColor.COLOR_PURPLE, SoundType.DEEPSLATE).strength(3.0F, 6.0F), new Item.Properties());

	public static final Block ECHORITE_SIFTITE_ORE = register("echorite_siftite_ore", FracturiaBlocks::siftiteOre,
		stone(MapColor.CRIMSON_NYLIUM, SoundType.TUFF).strength(3.0F, 3.0F).lightLevel(state -> SIFTITE_LIGHT), new Item.Properties());

	public static final Block SOMNOLITH_SIFTITE_ORE = register("somnolith_siftite_ore", FracturiaBlocks::siftiteOre,
		stone(MapColor.COLOR_PURPLE, SoundType.DEEPSLATE).strength(4.5F, 3.0F).lightLevel(state -> SIFTITE_LIGHT), new Item.Properties());

	public static final Block TIDESTONE_SIFTITE_ORE = register("tidestone_siftite_ore", FracturiaBlocks::siftiteOre,
		stone(MapColor.COLOR_LIGHT_BLUE, SoundType.TUFF).strength(3.0F, 3.0F).lightLevel(state -> SIFTITE_LIGHT), new Item.Properties());

	public static final Block MYCELITE_SIFTITE_ORE = register("mycelite_siftite_ore", FracturiaBlocks::siftiteOre,
		stone(MapColor.WARPED_HYPHAE, SoundType.NETHERRACK).strength(3.0F, 3.0F).lightLevel(state -> SIFTITE_LIGHT), new Item.Properties());

	/** La Résonite, le métal courant du Sift, dans chaque roche où elle pousse. */
	public static final Block ECHORITE_RESONITE_ORE = register("echorite_resonite_ore", Block::new,
		stone(MapColor.CRIMSON_NYLIUM, SoundType.TUFF).strength(3.0F, 3.0F), new Item.Properties());
	public static final Block SOMNOLITH_RESONITE_ORE = register("somnolith_resonite_ore", Block::new,
		stone(MapColor.COLOR_PURPLE, SoundType.DEEPSLATE).strength(4.5F, 3.0F), new Item.Properties());
	public static final Block TIDESTONE_RESONITE_ORE = register("tidestone_resonite_ore", Block::new,
		stone(MapColor.COLOR_LIGHT_BLUE, SoundType.TUFF).strength(3.0F, 3.0F), new Item.Properties());
	public static final Block MYCELITE_RESONITE_ORE = register("mycelite_resonite_ore", Block::new,
		stone(MapColor.WARPED_HYPHAE, SoundType.NETHERRACK).strength(3.0F, 3.0F), new Item.Properties());

	private static final int SOULWILLOW_LEAVES_LIGHT = 4;
	private static final int SOULWILLOW_LEAF_COLOR = 0xFF8BE0EC;
	private static final int WOODEN_BUTTON_TICKS = 30;

	public static final Block STRIPPED_SOULWILLOW_LOG = register("stripped_soulwillow_log", RotatedPillarBlock::new, soulwillow(), wood());
	public static final Block STRIPPED_SOULWILLOW_WOOD = register("stripped_soulwillow_wood", RotatedPillarBlock::new, soulwillow(), wood());
	public static final Block SOULWILLOW_LOG = register("soulwillow_log", bark(() -> STRIPPED_SOULWILLOW_LOG),
		soulwillow().mapColor(MapColor.CRIMSON_STEM), wood());
	public static final Block SOULWILLOW_WOOD = register("soulwillow_wood", bark(() -> STRIPPED_SOULWILLOW_WOOD),
		soulwillow().mapColor(MapColor.CRIMSON_STEM), wood());
	public static final Block SOULWILLOW_PLANKS = register("soulwillow_planks", Block::new, soulwillow().strength(2.0F, 3.0F), wood());

	/** Le feuillage du Saulâme éclaire doucement, à toute heure. */
	public static final Block SOULWILLOW_LEAVES = register("soulwillow_leaves",
		properties -> new UntintedParticleLeavesBlock(0.01F, ColorParticleOption.create(ParticleTypes.TINTED_LEAVES, SOULWILLOW_LEAF_COLOR),
			AmbientLeavesBlockSoundPlayer.noAmbientSound(), properties),
		Blocks.leavesProperties(SoundType.CHERRY_LEAVES).mapColor(MapColor.DIAMOND).lightLevel(state -> SOULWILLOW_LEAVES_LIGHT),
		new Item.Properties().compostable(ContextIntProviders.COMPOSTABLE_LOW));

	/** Les rideaux qui pendent du feuillage. Ils brillent plus fort pendant l'Endurance. */
	public static final Block HANGING_SOULWILLOW_LEAVES = register("hanging_soulwillow_leaves", HangingSoulwillowLeavesBlock::new,
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.DIAMOND)
			.sound(SoundType.CHERRY_LEAVES)
			.noCollision()
			.instabreak()
			.randomTicks()
			.ignitedByLava()
			.lightLevel(HangingSoulwillowLeavesBlock::light)
			.pushReaction(PushReaction.POPPED),
		new Item.Properties().compostable(ContextIntProviders.COMPOSTABLE_LOW));

	public static final Block SOULWILLOW_SAPLING = register("soulwillow_sapling",
		properties -> new SoulwillowSaplingBlock(SoulwillowSaplingBlock.COMMON, properties),
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.DIAMOND)
			.sound(SoundType.CHERRY_SAPLING)
			.noCollision()
			.instabreak()
			.randomTicks()
			.lightLevel(state -> SOULWILLOW_LEAVES_LIGHT)
			.pushReaction(PushReaction.POPPED),
		new Item.Properties().compostable(ContextIntProviders.COMPOSTABLE_LOW).cookingFuel(ContextIntProviders.COOKING_TIME_DRY_PLANTS));

	public static final Block POTTED_SOULWILLOW_SAPLING = registerWithoutItem("potted_soulwillow_sapling",
		properties -> new FlowerPotBlock(SOULWILLOW_SAPLING, properties), Blocks.flowerPotProperties().lightLevel(state -> SOULWILLOW_LEAVES_LIGHT));

	/** Les sons du bois de Saulâme sont ceux du cerisier. */
	private static final BlockSetType SOULWILLOW_SET = BlockSetTypeBuilder.copyOf(BlockSetType.CHERRY).register(Fracturia.id("soulwillow"));
	private static final WoodType SOULWILLOW_TYPE = WoodTypeBuilder.copyOf(WoodType.CHERRY).register(Fracturia.id("soulwillow"), SOULWILLOW_SET);

	public static final Block SOULWILLOW_STAIRS = register("soulwillow_stairs",
		properties -> new StairBlock(SOULWILLOW_PLANKS.defaultBlockState(), properties), soulwillowLike(Blocks.CHERRY_STAIRS), wood());
	public static final Block SOULWILLOW_SLAB = register("soulwillow_slab", SlabBlock::new, soulwillowLike(Blocks.CHERRY_SLAB),
		new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_SLABS));
	public static final Block SOULWILLOW_FENCE = register("soulwillow_fence", FenceBlock::new, soulwillowLike(Blocks.CHERRY_FENCE), wood());
	public static final Block SOULWILLOW_FENCE_GATE = register("soulwillow_fence_gate",
		properties -> new FenceGateBlock(SOULWILLOW_TYPE, properties), soulwillowLike(Blocks.CHERRY_FENCE_GATE), wood());
	public static final Block SOULWILLOW_DOOR = register("soulwillow_door", properties -> new DoorBlock(SOULWILLOW_SET, properties),
		soulwillowLike(Blocks.CHERRY_DOOR), DoubleHighBlockItem::new, new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_ITEMS_LARGE));
	public static final Block SOULWILLOW_TRAPDOOR = register("soulwillow_trapdoor", properties -> new TrapDoorBlock(SOULWILLOW_SET, properties),
		soulwillowLike(Blocks.CHERRY_TRAPDOOR), wood());
	public static final Block SOULWILLOW_BUTTON = register("soulwillow_button",
		properties -> new ButtonBlock(SOULWILLOW_SET, WOODEN_BUTTON_TICKS, properties), soulwillowLike(Blocks.CHERRY_BUTTON),
		new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_ITEMS_EXTRA_SMALL));
	public static final Block SOULWILLOW_PRESSURE_PLATE = register("soulwillow_pressure_plate",
		properties -> new PressurePlateBlock(SOULWILLOW_SET, properties), soulwillowLike(Blocks.CHERRY_PRESSURE_PLATE), wood());
	public static final Block SOULWILLOW_SHELF = register("soulwillow_shelf", ShelfBlock::new, soulwillowLike(Blocks.CHERRY_SHELF),
		wood().component(DataComponents.CONTAINER, ItemContainerContents.EMPTY));

	public static final Block SOULWILLOW_WALL_SIGN = registerWithoutItem("soulwillow_wall_sign",
		properties -> new WallSignBlock(SOULWILLOW_TYPE, properties), onWall("soulwillow_sign", soulwillowLike(Blocks.CHERRY_WALL_SIGN)));
	public static final Block SOULWILLOW_SIGN = register("soulwillow_sign", properties -> new StandingSignBlock(SOULWILLOW_TYPE, properties),
		soulwillowLike(Blocks.CHERRY_SIGN), (block, properties) -> new StandingAndWallBlockItem(block, SOULWILLOW_WALL_SIGN, Direction.DOWN, properties),
		new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_ITEMS_LARGE).stacksTo(16).signText());
	public static final Block SOULWILLOW_WALL_HANGING_SIGN = registerWithoutItem("soulwillow_wall_hanging_sign",
		properties -> new WallHangingSignBlock(SOULWILLOW_TYPE, properties), onWall("soulwillow_hanging_sign", soulwillowLike(Blocks.CHERRY_WALL_HANGING_SIGN)));
	public static final Block SOULWILLOW_HANGING_SIGN = register("soulwillow_hanging_sign",
		properties -> new CeilingHangingSignBlock(SOULWILLOW_TYPE, properties), soulwillowLike(Blocks.CHERRY_HANGING_SIGN),
		(block, properties) -> new HangingSignItem(block, SOULWILLOW_WALL_HANGING_SIGN, properties),
		new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_HANGING_SIGNS).stacksTo(16).signText());

	// Les plantes : lumière calme, puis lumière pendant l'Endurance.
	public static final Block MURMURSTALK = registerPlant("murmurstalk", properties -> new LuminousPlantBlock(12, 14, properties),
		plant(MapColor.DIAMOND).lightLevel(LuminousPlantBlock.light(6, 12)).randomTicks().offsetType(BlockBehaviour.OffsetType.XZ));
	public static final Block DREAMBULB = registerPlant("dreambulb", properties -> new LuminousPlantBlock(11, 13, properties),
		plant(MapColor.COLOR_PINK).lightLevel(LuminousPlantBlock.light(6, 12)).randomTicks().offsetType(BlockBehaviour.OffsetType.XZ));
	public static final Block VEILLEAF = registerPlant("veilleaf", properties -> new LuminousPlantBlock(14, 7, properties),
		plant(MapColor.COLOR_BLUE).lightLevel(LuminousPlantBlock.light(2, 6)).randomTicks());
	public static final Block EMBERBLOOM = registerPlant("emberbloom", properties -> new LuminousPlantBlock(11, 9, properties),
		plant(MapColor.COLOR_ORANGE).lightLevel(LuminousPlantBlock.light(4, 9)).randomTicks().offsetType(BlockBehaviour.OffsetType.XZ));
	public static final Block DREAMGRASS = registerPlant("dreamgrass", properties -> new SiftPlantBlock(13, 11, properties),
		plant(MapColor.WARPED_NYLIUM).replaceable().offsetType(BlockBehaviour.OffsetType.XZ));
	public static final Block GIANT_MURMURSTALK_STEM = registerPlant("giant_murmurstalk_stem",
		properties -> new GiantPlantBlock(() -> FracturiaBlocks.GIANT_MURMURSTALK_STEM, 8, properties),
		plant(MapColor.DIAMOND).lightLevel(LuminousPlantBlock.light(6, 12)).randomTicks());
	public static final Block GIANT_MURMURSTALK = registerPlant("giant_murmurstalk",
		properties -> new GiantPlantBlock(() -> FracturiaBlocks.GIANT_MURMURSTALK_STEM, 10, properties),
		plant(MapColor.DIAMOND).lightLevel(LuminousPlantBlock.light(9, 15)).randomTicks());
	public static final Block GIANT_DREAMBULB_STEM = registerPlant("giant_dreambulb_stem",
		properties -> new GiantPlantBlock(() -> FracturiaBlocks.GIANT_DREAMBULB_STEM, 6, properties),
		plant(MapColor.COLOR_PINK).lightLevel(LuminousPlantBlock.light(6, 12)).randomTicks());
	public static final Block GIANT_DREAMBULB = registerPlant("giant_dreambulb",
		properties -> new GiantPlantBlock(() -> FracturiaBlocks.GIANT_DREAMBULB_STEM, 14, properties),
		plant(MapColor.COLOR_PINK).lightLevel(LuminousPlantBlock.light(9, 15)).randomTicks());

	/** Les sols chauds des biomes : terre orange, limon pâle, et roche au sommet sombre. */
	public static final Block EMBERSOIL = register("embersoil", Block::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE).sound(SoundType.ROOTED_DIRT).strength(0.6F), new Item.Properties());
	public static final Block PALESILT = register("palesilt", Block::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.SAND).sound(SoundType.ROOTED_DIRT).strength(0.6F), new Item.Properties());
	public static final Block DUSK_ECHORITE = register("dusk_echorite", Block::new,
		stone(MapColor.TERRACOTTA_PURPLE, SoundType.TUFF).strength(1.5F, 6.0F), new Item.Properties());

	private static final int PALE_SOULWILLOW_LEAF_COLOR = 0xFFD0E7E1;

	/** Le Saulâme pâle des biomes chauds, avec sa propre famille de bois. */
	public static final Block STRIPPED_PALE_SOULWILLOW_LOG = register("stripped_pale_soulwillow_log", RotatedPillarBlock::new, paleSoulwillow(), wood());
	public static final Block STRIPPED_PALE_SOULWILLOW_WOOD = register("stripped_pale_soulwillow_wood", RotatedPillarBlock::new, paleSoulwillow(), wood());
	public static final Block PALE_SOULWILLOW_LOG = register("pale_soulwillow_log", bark(() -> STRIPPED_PALE_SOULWILLOW_LOG),
		paleSoulwillow().mapColor(MapColor.WARPED_STEM), wood());
	public static final Block PALE_SOULWILLOW_WOOD = register("pale_soulwillow_wood", bark(() -> STRIPPED_PALE_SOULWILLOW_WOOD),
		paleSoulwillow().mapColor(MapColor.WARPED_STEM), wood());
	public static final Block PALE_SOULWILLOW_PLANKS = register("pale_soulwillow_planks", Block::new, paleSoulwillow().strength(2.0F, 3.0F), wood());

	public static final Block PALE_SOULWILLOW_LEAVES = register("pale_soulwillow_leaves",
		properties -> new UntintedParticleLeavesBlock(0.01F, ColorParticleOption.create(ParticleTypes.TINTED_LEAVES, PALE_SOULWILLOW_LEAF_COLOR),
			AmbientLeavesBlockSoundPlayer.noAmbientSound(), properties),
		Blocks.leavesProperties(SoundType.CHERRY_LEAVES).mapColor(MapColor.WOOL).lightLevel(state -> SOULWILLOW_LEAVES_LIGHT),
		new Item.Properties().compostable(ContextIntProviders.COMPOSTABLE_LOW));
	public static final Block HANGING_PALE_SOULWILLOW_LEAVES = register("hanging_pale_soulwillow_leaves", HangingSoulwillowLeavesBlock::new,
		BlockBehaviour.Properties.ofFullCopy(HANGING_SOULWILLOW_LEAVES).mapColor(MapColor.WOOL),
		new Item.Properties().compostable(ContextIntProviders.COMPOSTABLE_LOW));
	public static final Block PALE_SOULWILLOW_SAPLING = register("pale_soulwillow_sapling",
		properties -> new SoulwillowSaplingBlock(SoulwillowSaplingBlock.PALE, properties),
		BlockBehaviour.Properties.ofFullCopy(SOULWILLOW_SAPLING).mapColor(MapColor.WOOL),
		new Item.Properties().compostable(ContextIntProviders.COMPOSTABLE_LOW).cookingFuel(ContextIntProviders.COOKING_TIME_DRY_PLANTS));
	public static final Block POTTED_PALE_SOULWILLOW_SAPLING = registerWithoutItem("potted_pale_soulwillow_sapling",
		properties -> new FlowerPotBlock(PALE_SOULWILLOW_SAPLING, properties),
		Blocks.flowerPotProperties().lightLevel(state -> SOULWILLOW_LEAVES_LIGHT));

	private static final BlockSetType PALE_SOULWILLOW_SET = BlockSetTypeBuilder.copyOf(BlockSetType.CHERRY).register(Fracturia.id("pale_soulwillow"));
	private static final WoodType PALE_SOULWILLOW_TYPE = WoodTypeBuilder.copyOf(WoodType.CHERRY).register(Fracturia.id("pale_soulwillow"), PALE_SOULWILLOW_SET);

	public static final Block PALE_SOULWILLOW_STAIRS = register("pale_soulwillow_stairs",
		properties -> new StairBlock(PALE_SOULWILLOW_PLANKS.defaultBlockState(), properties), paleSoulwillowLike(Blocks.CHERRY_STAIRS), wood());
	public static final Block PALE_SOULWILLOW_SLAB = register("pale_soulwillow_slab", SlabBlock::new, paleSoulwillowLike(Blocks.CHERRY_SLAB),
		new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_SLABS));
	public static final Block PALE_SOULWILLOW_FENCE = register("pale_soulwillow_fence", FenceBlock::new, paleSoulwillowLike(Blocks.CHERRY_FENCE), wood());
	public static final Block PALE_SOULWILLOW_FENCE_GATE = register("pale_soulwillow_fence_gate",
		properties -> new FenceGateBlock(PALE_SOULWILLOW_TYPE, properties), paleSoulwillowLike(Blocks.CHERRY_FENCE_GATE), wood());
	public static final Block PALE_SOULWILLOW_DOOR = register("pale_soulwillow_door", properties -> new DoorBlock(PALE_SOULWILLOW_SET, properties),
		paleSoulwillowLike(Blocks.CHERRY_DOOR), DoubleHighBlockItem::new, new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_ITEMS_LARGE));
	public static final Block PALE_SOULWILLOW_TRAPDOOR = register("pale_soulwillow_trapdoor", properties -> new TrapDoorBlock(PALE_SOULWILLOW_SET, properties),
		paleSoulwillowLike(Blocks.CHERRY_TRAPDOOR), wood());
	public static final Block PALE_SOULWILLOW_BUTTON = register("pale_soulwillow_button",
		properties -> new ButtonBlock(PALE_SOULWILLOW_SET, WOODEN_BUTTON_TICKS, properties), paleSoulwillowLike(Blocks.CHERRY_BUTTON),
		new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_ITEMS_EXTRA_SMALL));
	public static final Block PALE_SOULWILLOW_PRESSURE_PLATE = register("pale_soulwillow_pressure_plate",
		properties -> new PressurePlateBlock(PALE_SOULWILLOW_SET, properties), paleSoulwillowLike(Blocks.CHERRY_PRESSURE_PLATE), wood());
	public static final Block PALE_SOULWILLOW_SHELF = register("pale_soulwillow_shelf", ShelfBlock::new, paleSoulwillowLike(Blocks.CHERRY_SHELF),
		wood().component(DataComponents.CONTAINER, ItemContainerContents.EMPTY));

	public static final Block PALE_SOULWILLOW_WALL_SIGN = registerWithoutItem("pale_soulwillow_wall_sign",
		properties -> new WallSignBlock(PALE_SOULWILLOW_TYPE, properties), onWall("pale_soulwillow_sign", paleSoulwillowLike(Blocks.CHERRY_WALL_SIGN)));
	public static final Block PALE_SOULWILLOW_SIGN = register("pale_soulwillow_sign", properties -> new StandingSignBlock(PALE_SOULWILLOW_TYPE, properties),
		paleSoulwillowLike(Blocks.CHERRY_SIGN), (block, properties) -> new StandingAndWallBlockItem(block, PALE_SOULWILLOW_WALL_SIGN, Direction.DOWN, properties),
		new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_ITEMS_LARGE).stacksTo(16).signText());
	public static final Block PALE_SOULWILLOW_WALL_HANGING_SIGN = registerWithoutItem("pale_soulwillow_wall_hanging_sign",
		properties -> new WallHangingSignBlock(PALE_SOULWILLOW_TYPE, properties), onWall("pale_soulwillow_hanging_sign", paleSoulwillowLike(Blocks.CHERRY_WALL_HANGING_SIGN)));
	public static final Block PALE_SOULWILLOW_HANGING_SIGN = register("pale_soulwillow_hanging_sign",
		properties -> new CeilingHangingSignBlock(PALE_SOULWILLOW_TYPE, properties), paleSoulwillowLike(Blocks.CHERRY_HANGING_SIGN),
		(block, properties) -> new HangingSignItem(block, PALE_SOULWILLOW_WALL_HANGING_SIGN, properties),
		new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_HANGING_SIGNS).stacksTo(16).signText());

	public static final Block CHORAL_GRASS = registerPlant("choral_grass", properties -> new SiftPlantBlock(14, 14, properties),
		plant(MapColor.WARPED_NYLIUM).replaceable());
	public static final Block EMBERGRASS = registerPlant("embergrass", properties -> new SiftPlantBlock(13, 9, properties),
		plant(MapColor.COLOR_ORANGE).replaceable().offsetType(BlockBehaviour.OffsetType.XZ));
	public static final Block SOLFLEAF = registerPlant("solfleaf", properties -> new SiftPlantBlock(14, 14, properties),
		plant(MapColor.COLOR_YELLOW));
	public static final Block CHIMEBLOOM = registerPlant("chimebloom", properties -> new SiftPlantBlock(13, 10, properties),
		plant(MapColor.COLOR_YELLOW).offsetType(BlockBehaviour.OffsetType.XZ));
	public static final Block WHISPERLET = registerPlant("whisperlet", properties -> new SiftPlantBlock(14, 5, properties),
		plant(MapColor.SNOW).offsetType(BlockBehaviour.OffsetType.XZ));
	public static final Block SKYBELL = registerPlant("skybell", properties -> new SiftPlantBlock(12, 14, properties),
		plant(MapColor.COLOR_LIGHT_BLUE).offsetType(BlockBehaviour.OffsetType.XZ));

	/** Les 4 biomes pâles et bleus : sable de mue, croûte d'ichor, gravier sourd, roches bleues, mousses. */
	public static final Block HUSKDUST = register("huskdust", Block::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.SAND).sound(SoundType.SAND).strength(0.5F), new Item.Properties());
	public static final Block ICHOR_CRUST = register("ichor_crust", Block::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).sound(SoundType.CALCITE).strength(0.6F), new Item.Properties());
	public static final Block MUTED_GRAVEL = register("muted_gravel", Block::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_GRAY).sound(SoundType.GRAVEL).strength(0.6F), new Item.Properties());
	public static final Block TIDESTONE = register("tidestone", Block::new,
		stone(MapColor.WARPED_STEM, SoundType.TUFF).strength(1.5F, 6.0F), new Item.Properties());
	public static final Block MYCELITE = register("mycelite", Block::new,
		stone(MapColor.WARPED_HYPHAE, SoundType.NETHERRACK).strength(1.5F, 6.0F), new Item.Properties());
	public static final Block GILDMOSS = register("gildmoss", Block::new,
		stone(MapColor.GOLD, SoundType.NYLIUM).strength(1.0F, 3.0F), new Item.Properties());
	public static final Block HUSHMOSS = register("hushmoss", Block::new,
		stone(MapColor.SNOW, SoundType.NYLIUM).strength(1.0F, 3.0F), new Item.Properties());
	/** Les ossements des Fredonneurs. */
	public static final Block HUMBLER_BONE = register("humbler_bone", Block::new,
		stone(MapColor.SAND, SoundType.BONE_BLOCK).strength(2.0F, 6.0F), new Item.Properties());
	/** Le cocon vide d'un Humbler, dans le terrier de l'Imago. */
	public static final Block HUMBLER_COCOON = register("humbler_cocoon", Block::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_PINK).sound(SoundType.WART_BLOCK).strength(0.6F), new Item.Properties());
	/** Ferme le trou de l'Imago tant qu'il dort : on marche dessus, et lui seul peut le déchirer. Incassable, et sans objet. */
	public static final Block HUMBLER_VEIL = registerWithoutItem("humbler_veil", TransparentBlock::new,
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.TERRACOTTA_PINK)
			.sound(SoundType.WART_BLOCK)
			.noOcclusion()
			.strength(-1.0F, 3600000.0F)
			.pushReaction(PushReaction.IMMOVEABLE)
			.noLootTable());
	/** L'autel qui réveille l'Imago. Aussi solide que celui du portail : le casser bloquerait le combat. */
	public static final Block HUMBLER_SHRINE = register("humbler_shrine", HumblerShrineBlock::new,
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.SAND)
			.sound(SoundType.BONE_BLOCK)
			.strength(55.0F, 1200.0F)
			.pushReaction(PushReaction.IMMOVEABLE)
			.lightLevel(state -> state.getValue(HumblerShrineBlock.ASLEEP) ? 12 : 0)
			.noLootTable(),
		new Item.Properties());
	/** La Forge d'âmes, où la Résonite devient de la Siftite. */
	public static final Block SOUL_FORGE = register("soul_forge", SoulForgeBlock::new,
		stone(MapColor.COLOR_PURPLE, SoundType.DEEPSLATE).strength(5.0F, 1200.0F).noOcclusion().lightLevel(state -> 9), new Item.Properties());
	public static final Block SPORECAP = register("sporecap", Block::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.DIAMOND).sound(SoundType.WART_BLOCK).strength(0.4F).lightLevel(state -> 3), new Item.Properties());
	public static final Block SPORECAP_RIM = register("sporecap_rim", Block::new,
		BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).sound(SoundType.WART_BLOCK).strength(0.4F).lightLevel(state -> 5), new Item.Properties());
	public static final Block VERMEIL_LEAVES = register("vermeil_leaves",
		properties -> new UntintedParticleLeavesBlock(0.01F, ColorParticleOption.create(ParticleTypes.TINTED_LEAVES, 0xFFCC3032),
			AmbientLeavesBlockSoundPlayer.noAmbientSound(), properties),
		Blocks.leavesProperties(SoundType.AZALEA_LEAVES).mapColor(MapColor.COLOR_RED), new Item.Properties());
	public static final Block GILDGRASS = registerPlant("gildgrass", properties -> new SiftPlantBlock(13, 12, properties),
		plant(MapColor.GOLD).replaceable().offsetType(BlockBehaviour.OffsetType.XZ));
	public static final Block HUSHFERN = registerPlant("hushfern", properties -> new SiftPlantBlock(13, 11, properties),
		plant(MapColor.SNOW).offsetType(BlockBehaviour.OffsetType.XZ));
	public static final Block ROSEBIT = registerPlant("rosebit", properties -> new SiftPlantBlock(12, 5, properties),
		plant(MapColor.COLOR_PINK).lightLevel(state -> 5).offsetType(BlockBehaviour.OffsetType.XZ));
	public static final Block SIFTLOTUS = registerPlant("siftlotus", properties -> new SiftPlantBlock(14, 6, properties),
		plant(MapColor.COLOR_PURPLE).lightLevel(state -> 6));

	/** Lullaby Cave : des lianes qui pendent des voûtes, avec une lumière au bout. */
	public static final Block LULLVINE = registerPlant("lullvine", LullvineBlock::new, plant(MapColor.TERRACOTTA_RED).noOcclusion());
	public static final Block LULLBULB = registerPlant("lullbulb", LullvineBlock::new, plant(MapColor.COLOR_ORANGE).noOcclusion().lightLevel(state -> 15));

	/** L'ichor des bassins. Il éclaire doucement. */
	public static final Block ICHOR = registerWithoutItem("ichor", properties -> new LiquidBlock(FracturiaFluids.ICHOR, properties),
		BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).mapColor(MapColor.COLOR_CYAN).lightLevel(state -> 7));

	// ===== ARKONIA =====

	// ===== BIRUNIA =====

	// ===== ICEOLIA =====

	// ===== IRIDIA =====

	// ===== LUMINIA =====

	// ===== STELLARIA =====

	// ===== VELIA =====

	// ===== ZYPHIA =====

	// ===== XYLOGIA =====

	private FracturiaBlocks() {
	}

	/** Une pierre : il faut une pioche pour la récupérer. */
	private static BlockBehaviour.Properties stone(MapColor color, SoundType sound) {
		return BlockBehaviour.Properties.of().mapColor(color).sound(sound).instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops();
	}

	/** Une plante : on la traverse et elle casse d'un coup. */
	private static BlockBehaviour.Properties plant(MapColor color) {
		return BlockBehaviour.Properties.of().mapColor(color).sound(SoundType.AZALEA).noCollision().instabreak().ignitedByLava()
			.pushReaction(PushReaction.POPPED);
	}

	/** Un bois de Saulâme, à la couleur des planches. */
	private static BlockBehaviour.Properties soulwillow() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_PINK).sound(SoundType.CHERRY_WOOD).instrument(NoteBlockInstrument.BASS)
			.strength(2.0F).ignitedByLava();
	}

	private static BlockBehaviour.Properties paleSoulwillow() {
		return soulwillow().mapColor(MapColor.GLOW_LICHEN);
	}

	/** Mêmes réglages qu'un bloc en cerisier, à la couleur du Saulâme sur les cartes. */
	private static BlockBehaviour.Properties soulwillowLike(Block cherry) {
		return BlockBehaviour.Properties.ofFullCopy(cherry).mapColor(MapColor.TERRACOTTA_PINK);
	}

	private static BlockBehaviour.Properties paleSoulwillowLike(Block cherry) {
		return BlockBehaviour.Properties.ofFullCopy(cherry).mapColor(MapColor.GLOW_LICHEN);
	}

	/** La version murale d'une pancarte : elle partage le nom et le butin de la pancarte posée. */
	private static BlockBehaviour.Properties onWall(String sign, BlockBehaviour.Properties properties) {
		return properties
			.overrideLootTable(Optional.of(ResourceKey.create(Registries.LOOT_TABLE, Fracturia.id("blocks/" + sign))))
			.overrideDescription("block.fracturia." + sign);
	}

	private static Function<BlockBehaviour.Properties, Block> bark(Supplier<Block> stripped) {
		return properties -> new SoulwillowLogBlock(stripped, properties);
	}

	/** Un objet en bois : il sert de combustible. */
	private static Item.Properties wood() {
		return new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS);
	}

	private static Block siftiteOre(BlockBehaviour.Properties properties) {
		return new DropExperienceBlock(UniformInt.of(2, 5), properties);
	}

	private static <T extends Block> T register(String name, Function<BlockBehaviour.Properties, T> factory,
		BlockBehaviour.Properties properties, Item.Properties itemProperties) {
		return register(name, factory, properties, BlockItem::new, itemProperties);
	}

	/** Pour les blocs dont l'objet se pose d'une façon particulière : porte, pancartes. */
	private static <T extends Block> T register(String name, Function<BlockBehaviour.Properties, T> factory,
		BlockBehaviour.Properties properties, BiFunction<Block, Item.Properties, Item> itemFactory, Item.Properties itemProperties) {
		T block = registerWithoutItem(name, factory, properties);
		FracturiaItems.register(name, finalProperties -> itemFactory.apply(block, finalProperties), itemProperties.useBlockDescriptionPrefix());
		return block;
	}

	/** Une plante du Sift : son objet se composte. */
	private static Block registerPlant(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
		return register(name, factory, properties, new Item.Properties().compostable(ContextIntProviders.COMPOSTABLE_LOW));
	}

	private static <T extends Block> T registerWithoutItem(String name, Function<BlockBehaviour.Properties, T> factory,
		BlockBehaviour.Properties properties) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Fracturia.id(name));
		return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
	}

	/** Force le chargement de la classe, donc l'enregistrement des blocs, puis complète leurs réglages. */
	public static void register() {
		FlammableBlockRegistry fire = FlammableBlockRegistry.getDefaultInstance();
		for (Block log : new Block[]{SOULWILLOW_LOG, SOULWILLOW_WOOD, STRIPPED_SOULWILLOW_LOG, STRIPPED_SOULWILLOW_WOOD, PALE_SOULWILLOW_LOG,
			PALE_SOULWILLOW_WOOD, STRIPPED_PALE_SOULWILLOW_LOG, STRIPPED_PALE_SOULWILLOW_WOOD}) {
			fire.add(log, 5, 5);
		}
		for (Block plank : new Block[]{SOULWILLOW_PLANKS, SOULWILLOW_STAIRS, SOULWILLOW_SLAB, SOULWILLOW_FENCE, SOULWILLOW_FENCE_GATE,
			PALE_SOULWILLOW_PLANKS, PALE_SOULWILLOW_STAIRS, PALE_SOULWILLOW_SLAB, PALE_SOULWILLOW_FENCE, PALE_SOULWILLOW_FENCE_GATE}) {
			fire.add(plank, 5, 20);
		}
		fire.add(SOULWILLOW_LEAVES, 30, 60);
		fire.add(PALE_SOULWILLOW_LEAVES, 30, 60);
		fire.add(VERMEIL_LEAVES, 30, 60);
		fire.add(HANGING_SOULWILLOW_LEAVES, 5, 100);
		fire.add(HANGING_PALE_SOULWILLOW_LEAVES, 5, 100);
		for (Block plant : new Block[]{MURMURSTALK, DREAMBULB, VEILLEAF, EMBERBLOOM, DREAMGRASS, GIANT_MURMURSTALK_STEM, GIANT_MURMURSTALK,
			GIANT_DREAMBULB_STEM, GIANT_DREAMBULB, CHORAL_GRASS, EMBERGRASS, SOLFLEAF, CHIMEBLOOM, WHISPERLET, SKYBELL,
			GILDGRASS, HUSHFERN, ROSEBIT, SIFTLOTUS, LULLVINE, LULLBULB}) {
			fire.add(plant, 60, 100);
		}

		BlockEntityTypes.SIGN.addValidBlock(SOULWILLOW_SIGN);
		BlockEntityTypes.SIGN.addValidBlock(PALE_SOULWILLOW_SIGN);
		BlockEntityTypes.SIGN.addValidBlock(SOULWILLOW_WALL_SIGN);
		BlockEntityTypes.SIGN.addValidBlock(PALE_SOULWILLOW_WALL_SIGN);
		BlockEntityTypes.HANGING_SIGN.addValidBlock(SOULWILLOW_HANGING_SIGN);
		BlockEntityTypes.HANGING_SIGN.addValidBlock(PALE_SOULWILLOW_HANGING_SIGN);
		BlockEntityTypes.HANGING_SIGN.addValidBlock(SOULWILLOW_WALL_HANGING_SIGN);
		BlockEntityTypes.HANGING_SIGN.addValidBlock(PALE_SOULWILLOW_WALL_HANGING_SIGN);
		BlockEntityTypes.SHELF.addValidBlock(SOULWILLOW_SHELF);
		BlockEntityTypes.SHELF.addValidBlock(PALE_SOULWILLOW_SHELF);
	}
}
