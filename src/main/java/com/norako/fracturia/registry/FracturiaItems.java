package com.norako.fracturia.registry;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.dimension.sift.item.BossHeartItem;
import com.norako.fracturia.dimension.sift.item.ImagoCarapace;
import com.norako.fracturia.dimension.sift.item.MonarchPlumeItem;
import com.norako.fracturia.dimension.sift.item.ResoniteEquipment;
import com.norako.fracturia.dimension.sift.item.SiftRemedies;
import com.norako.fracturia.dimension.sift.item.SiftiteEquipment;
import com.norako.fracturia.dimension.sift.soul.BossHeart;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.dispenser.BoatDispenseItemBehavior;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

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

	/** La Résonite, le métal courant du Sift : brute dans le minerai, puis fondue en lingot. */
	public static final Item RAW_RESONITE = register("raw_resonite", Item::new, new Item.Properties());
	public static final Item RESONITE_INGOT = register("resonite_ingot", Item::new, new Item.Properties());

	/** L'équipement en Résonite, au niveau du diamant. */
	public static final Item RESONITE_SWORD = register("resonite_sword", Item::new, new Item.Properties().sword(ResoniteEquipment.TOOLS, 3.0F, -2.4F));
	public static final Item RESONITE_SPEAR = register("resonite_spear", Item::new,
		new Item.Properties().spear(ResoniteEquipment.TOOLS, 1.05F, 1.075F, 0.5F, 3.0F, 10.0F, 6.5F, 5.1F, 10.0F, 4.6F));
	public static final Item RESONITE_AXE = register("resonite_axe", Item::new, new Item.Properties().axe(ResoniteEquipment.TOOLS, 5.0F, -3.0F));
	public static final Item RESONITE_PICKAXE = register("resonite_pickaxe", Item::new, new Item.Properties().pickaxe(ResoniteEquipment.TOOLS, 1.0F, -2.8F));
	public static final Item RESONITE_SHOVEL = register("resonite_shovel", Item::new, new Item.Properties().shovel(ResoniteEquipment.TOOLS, 1.5F, -3.0F));
	public static final Item RESONITE_HOE = register("resonite_hoe", Item::new, new Item.Properties().hoe(ResoniteEquipment.TOOLS, -3.0F, 0.0F));
	public static final Item RESONITE_HELMET = register("resonite_helmet", Item::new, new Item.Properties().humanoidArmor(ResoniteEquipment.ARMOR, ArmorType.HELMET));
	public static final Item RESONITE_CHESTPLATE = register("resonite_chestplate", Item::new,
		new Item.Properties().humanoidArmor(ResoniteEquipment.ARMOR, ArmorType.CHESTPLATE));
	public static final Item RESONITE_LEGGINGS = register("resonite_leggings", Item::new,
		new Item.Properties().humanoidArmor(ResoniteEquipment.ARMOR, ArmorType.LEGGINGS));
	public static final Item RESONITE_BOOTS = register("resonite_boots", Item::new, new Item.Properties().humanoidArmor(ResoniteEquipment.ARMOR, ArmorType.BOOTS));

	/** L'équipement en Siftite, qui sort de la Forge d'âmes. */
	public static final Item SIFTITE_SWORD = register("siftite_sword", Item::new, SiftiteEquipment.weapon().sword(SiftiteEquipment.TOOLS, 3.0F, -2.4F));
	public static final Item SIFTITE_SPEAR = register("siftite_spear", Item::new,
		SiftiteEquipment.weapon().spear(SiftiteEquipment.TOOLS, 1.15F, 1.2F, 0.4F, 2.5F, 9.0F, 5.5F, 5.1F, 8.75F, 4.6F));
	public static final Item SIFTITE_AXE = register("siftite_axe", Item::new, SiftiteEquipment.weapon().axe(SiftiteEquipment.TOOLS, 5.0F, -3.0F));
	public static final Item SIFTITE_PICKAXE = register("siftite_pickaxe", Item::new, new Item.Properties().pickaxe(SiftiteEquipment.TOOLS, 1.0F, -2.8F));
	public static final Item SIFTITE_SHOVEL = register("siftite_shovel", Item::new, new Item.Properties().shovel(SiftiteEquipment.TOOLS, 1.5F, -3.0F));
	public static final Item SIFTITE_HOE = register("siftite_hoe", Item::new, new Item.Properties().hoe(SiftiteEquipment.TOOLS, -6.0F, 0.0F));
	public static final Item SIFTITE_HELMET = register("siftite_helmet", Item::new, SiftiteEquipment.armor(ArmorType.HELMET));
	public static final Item SIFTITE_CHESTPLATE = register("siftite_chestplate", Item::new, SiftiteEquipment.armor(ArmorType.CHESTPLATE));
	public static final Item SIFTITE_LEGGINGS = register("siftite_leggings", Item::new, SiftiteEquipment.armor(ArmorType.LEGGINGS));
	public static final Item SIFTITE_BOOTS = register("siftite_boots", Item::new, SiftiteEquipment.armor(ArmorType.BOOTS));

	/** Le butin des trois familles, et ce qu'on en fait. */
	public static final Item SIFTER_NECTAR = register("sifter_nectar", Item::new, new Item.Properties());
	public static final Item NECTAR_FLASK = register("nectar_flask", Item::new, SiftRemedies.nectar());
	public static final Item HUMBLER_CHITIN = register("humbler_chitin", Item::new, new Item.Properties());
	public static final Item CHITIN_BALM = register("chitin_balm", Item::new, SiftRemedies.balm());
	public static final Item SCULKER_CLAW = register("sculker_claw", Item::new, new Item.Properties());

	/** Ce que laissent les boss. */
	public static final Item HARMONIZER_HEART = register("harmonizer_heart", properties -> new BossHeartItem(BossHeart.HARMONIZER, properties), BossHeartItem.properties(BossHeart.HARMONIZER));
	public static final Item BURROWER_HEART = register("burrower_heart", properties -> new BossHeartItem(BossHeart.BURROWER, properties), BossHeartItem.properties(BossHeart.BURROWER));
	public static final Item WARDEN_HEART = register("warden_heart", properties -> new BossHeartItem(BossHeart.WARDEN, properties), BossHeartItem.properties(BossHeart.WARDEN));
	public static final Item IMAGO_HEART = register("imago_heart", properties -> new BossHeartItem(BossHeart.IMAGO, properties), BossHeartItem.properties(BossHeart.IMAGO));
	public static final Item MONARCH_HEART = register("monarch_heart", properties -> new BossHeartItem(BossHeart.MONARCH, properties), BossHeartItem.properties(BossHeart.MONARCH));
	public static final Item IMAGO_CARAPACE = register("imago_carapace", Item::new, ImagoCarapace.properties());
	public static final Item MONARCH_PLUME = register("monarch_plume", MonarchPlumeItem::new, MonarchPlumeItem.properties());

	public static final Item ICHOR_BUCKET = register("ichor_bucket", properties -> new BucketItem(FracturiaFluids.ICHOR, properties),
		new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1));

	public static final Item WILD_ECHO_GOLEM_SPAWN_EGG = register("wild_echo_golem_spawn_egg", SpawnEggItem::new, new Item.Properties().spawnEgg(FracturiaEntities.WILD_ECHO_GOLEM));
	public static final Item SINGER_SPAWN_EGG = register("singer_spawn_egg", SpawnEggItem::new, new Item.Properties().spawnEgg(FracturiaEntities.SINGER));
	public static final Item SEEDLING_SPAWN_EGG = register("seedling_spawn_egg", SpawnEggItem::new, new Item.Properties().spawnEgg(FracturiaEntities.SEEDLING));
	public static final Item POLLINATOR_SPAWN_EGG = register("pollinator_spawn_egg", SpawnEggItem::new, new Item.Properties().spawnEgg(FracturiaEntities.POLLINATOR));
	public static final Item NESTER_SPAWN_EGG = register("nester_spawn_egg", SpawnEggItem::new, new Item.Properties().spawnEgg(FracturiaEntities.NESTER));
	public static final Item SENTINEL_SPAWN_EGG = register("sentinel_spawn_egg", SpawnEggItem::new, new Item.Properties().spawnEgg(FracturiaEntities.SENTINEL));
	public static final Item SPROUT_SPAWN_EGG = register("sprout_spawn_egg", SpawnEggItem::new, new Item.Properties().spawnEgg(FracturiaEntities.SPROUT));
	public static final Item HARMONIZER_SPAWN_EGG = register("harmonizer_spawn_egg", SpawnEggItem::new, new Item.Properties().spawnEgg(FracturiaEntities.HARMONIZER));
	public static final Item HUMBLER_MITE_SPAWN_EGG = register("humbler_mite_spawn_egg", SpawnEggItem::new, new Item.Properties().spawnEgg(FracturiaEntities.HUMBLER_MITE));
	public static final Item HUMBLER_GRUB_SPAWN_EGG = register("humbler_grub_spawn_egg", SpawnEggItem::new, new Item.Properties().spawnEgg(FracturiaEntities.HUMBLER_GRUB));
	public static final Item HUMBLER_NYMPH_SPAWN_EGG = register("humbler_nymph_spawn_egg", SpawnEggItem::new, new Item.Properties().spawnEgg(FracturiaEntities.HUMBLER_NYMPH));
	public static final Item HUMBLER_BURROWER_SPAWN_EGG = register("humbler_burrower_spawn_egg", SpawnEggItem::new, new Item.Properties().spawnEgg(FracturiaEntities.HUMBLER_BURROWER));
	public static final Item HUMBLER_IMAGO_SPAWN_EGG = register("humbler_imago_spawn_egg", SpawnEggItem::new, new Item.Properties().spawnEgg(FracturiaEntities.HUMBLER_IMAGO));
	public static final Item TRAPPER_SPAWN_EGG = register("trapper_spawn_egg", SpawnEggItem::new, new Item.Properties().spawnEgg(FracturiaEntities.TRAPPER));
	public static final Item HUNTER_SPAWN_EGG = register("hunter_spawn_egg", SpawnEggItem::new, new Item.Properties().spawnEgg(FracturiaEntities.HUNTER));
	public static final Item SCAVENGER_SPAWN_EGG = register("scavenger_spawn_egg", SpawnEggItem::new, new Item.Properties().spawnEgg(FracturiaEntities.SCAVENGER));
	public static final Item STALKER_SPAWN_EGG = register("stalker_spawn_egg", SpawnEggItem::new, new Item.Properties().spawnEgg(FracturiaEntities.STALKER));
	public static final Item MONARCH_SPAWN_EGG = register("monarch_spawn_egg", SpawnEggItem::new, new Item.Properties().spawnEgg(FracturiaEntities.MONARCH));

	public static final Item SOULWILLOW_BOAT = register("soulwillow_boat",
		properties -> new BoatItem(FracturiaEntities.SOULWILLOW_BOAT, properties), boat());
	public static final Item SOULWILLOW_CHEST_BOAT = register("soulwillow_chest_boat",
		properties -> new BoatItem(FracturiaEntities.SOULWILLOW_CHEST_BOAT, properties), boat());

	public static final Item PALE_SOULWILLOW_BOAT = register("pale_soulwillow_boat",
		properties -> new BoatItem(FracturiaEntities.PALE_SOULWILLOW_BOAT, properties), boat());
	public static final Item PALE_SOULWILLOW_CHEST_BOAT = register("pale_soulwillow_chest_boat",
		properties -> new BoatItem(FracturiaEntities.PALE_SOULWILLOW_CHEST_BOAT, properties), boat());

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

	private static Item.Properties boat() {
		return new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_BOATS).stacksTo(1);
	}

	public static <T extends Item> T register(String name, Function<Item.Properties, T> factory, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Fracturia.id(name));
		T item = factory.apply(properties.setId(key));
		return Registry.register(BuiltInRegistries.ITEM, key, item);
	}

	/** Force le chargement de la classe, donc l'enregistrement des objets, puis apprend aux distributeurs à poser les bateaux. */
	public static void register() {
		DispenserBlock.registerBehavior(SOULWILLOW_BOAT, new BoatDispenseItemBehavior(FracturiaEntities.SOULWILLOW_BOAT));
		DispenserBlock.registerBehavior(PALE_SOULWILLOW_BOAT, new BoatDispenseItemBehavior(FracturiaEntities.PALE_SOULWILLOW_BOAT));
		DispenserBlock.registerBehavior(SOULWILLOW_CHEST_BOAT, new BoatDispenseItemBehavior(FracturiaEntities.SOULWILLOW_CHEST_BOAT));
		DispenserBlock.registerBehavior(PALE_SOULWILLOW_CHEST_BOAT, new BoatDispenseItemBehavior(FracturiaEntities.PALE_SOULWILLOW_CHEST_BOAT));
	}
}
