package com.norako.fracturia.dimension.sift.item;

import com.norako.fracturia.Fracturia;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;

/**
 * Les réglages de l'équipement en Résonite : la force du diamant, un peu plus solide et plus facile à enchanter.
 */
public final class ResoniteEquipment {
	/** Ce qui fabrique et répare l'équipement en Résonite. */
	public static final TagKey<Item> MATERIALS = TagKey.create(Registries.ITEM, Fracturia.id("resonite_equipment_materials"));
	public static final ResourceKey<EquipmentAsset> LOOK = ResourceKey.create(EquipmentAssets.ROOT_ID, Fracturia.id("resonite"));

	private static final int ENCHANTABILITY = 16;

	/** Solidité, vitesse de minage, dégâts en plus. */
	public static final ToolMaterial TOOLS = new ToolMaterial(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1800, 8.0F, 3.0F, ENCHANTABILITY, MATERIALS);

	public static final ArmorMaterial ARMOR = new ArmorMaterial(35,
		Map.of(ArmorType.BOOTS, 3, ArmorType.LEGGINGS, 6, ArmorType.CHESTPLATE, 8, ArmorType.HELMET, 3),
		ENCHANTABILITY, SoundEvents.ARMOR_EQUIP_GOLD, 2.0F, 0.0F, MATERIALS, LOOK);

	private ResoniteEquipment() {
	}
}
