package com.norako.fracturia.registry;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.dimension.sift.block.DreammossBlock;
import com.norako.fracturia.dimension.sift.block.HangingSoulwillowLeavesBlock;
import com.norako.fracturia.dimension.sift.block.SiftMembraneBlock;
import com.norako.fracturia.dimension.sift.block.SonorousDeepslateBlock;
import com.norako.fracturia.dimension.sift.block.SoulNoteBlock;
import com.norako.fracturia.dimension.sift.block.SoulwillowLogBlock;
import com.norako.fracturia.dimension.sift.block.SoulwillowSaplingBlock;
import java.util.function.Function;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.UntintedParticleLeavesBlock;
import net.minecraft.world.level.block.sounds.AmbientLeavesBlockSoundPlayer;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/**
 * Registre des blocs de Fracturia, rangés par dimension. Chaque bloc reçoit aussi son objet, sauf la membrane.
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

	private static final int SOULWILLOW_LEAVES_LIGHT = 4;
	private static final int SOULWILLOW_LEAF_COLOR = 0xFF8BE0EC;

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

	public static final Block SOULWILLOW_SAPLING = register("soulwillow_sapling", SoulwillowSaplingBlock::new,
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.DIAMOND)
			.sound(SoundType.CHERRY_SAPLING)
			.noCollision()
			.instabreak()
			.randomTicks()
			.lightLevel(state -> SOULWILLOW_LEAVES_LIGHT)
			.pushReaction(PushReaction.POPPED),
		new Item.Properties().compostable(ContextIntProviders.COMPOSTABLE_LOW).cookingFuel(ContextIntProviders.COOKING_TIME_DRY_PLANTS));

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

	/** Un bois de Saulâme, à la couleur des planches. */
	private static BlockBehaviour.Properties soulwillow() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_PINK).sound(SoundType.CHERRY_WOOD).instrument(NoteBlockInstrument.BASS)
			.strength(2.0F).ignitedByLava();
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
		T block = registerWithoutItem(name, factory, properties);
		FracturiaItems.register(name, finalProperties -> new BlockItem(block, finalProperties), itemProperties.useBlockDescriptionPrefix());
		return block;
	}

	private static <T extends Block> T registerWithoutItem(String name, Function<BlockBehaviour.Properties, T> factory,
		BlockBehaviour.Properties properties) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Fracturia.id(name));
		return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
	}

	/** Force le chargement de la classe, donc l'enregistrement des blocs, puis règle ceux qui brûlent. */
	public static void register() {
		FlammableBlockRegistry fire = FlammableBlockRegistry.getDefaultInstance();
		for (Block log : new Block[]{SOULWILLOW_LOG, SOULWILLOW_WOOD, STRIPPED_SOULWILLOW_LOG, STRIPPED_SOULWILLOW_WOOD}) {
			fire.add(log, 5, 5);
		}
		fire.add(SOULWILLOW_PLANKS, 5, 20);
		fire.add(SOULWILLOW_LEAVES, 30, 60);
		fire.add(HANGING_SOULWILLOW_LEAVES, 5, 100);
	}
}
