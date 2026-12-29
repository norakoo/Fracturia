package com.norako.fracturia.dimension.sift.item;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.registry.FracturiaItems;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;

/**
 * Les réglages de l'équipement en Siftite, avant tout accord. Ce que chaque accord ajoute est dans {@link SiftiteTuning}.
 */
public final class SiftiteEquipment {
	/** Ce qui répare l'équipement en Siftite. */
	public static final TagKey<Item> MATERIALS = TagKey.create(Registries.ITEM, Fracturia.id("siftite_equipment_materials"));
	/** Les armes qui arrachent une âme de plus à chaque créature tuée. */
	public static final TagKey<Item> SOUL_REAPERS = TagKey.create(Registries.ITEM, Fracturia.id("soul_reapers"));
	public static final int REAPED_SOULS = 1;

	private static final int ENCHANTABILITY = 18;

	/** Solidité, vitesse de minage, dégâts en plus. */
	public static final ToolMaterial TOOLS = new ToolMaterial(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 2500, 10.0F, 6.0F, ENCHANTABILITY, MATERIALS);

	public static final ArmorMaterial ARMOR = new ArmorMaterial(45,
		Map.of(ArmorType.BOOTS, 4, ArmorType.LEGGINGS, 7, ArmorType.CHESTPLATE, 9, ArmorType.HELMET, 4),
		ENCHANTABILITY, SoundEvents.ARMOR_EQUIP_NETHERITE, 4.0F, 0.0F, MATERIALS, look(0));

	private SiftiteEquipment() {
	}

	/** L'aspect porté : le cristal brille plus à chaque accord. */
	public static ResourceKey<EquipmentAsset> look(int level) {
		return ResourceKey.create(EquipmentAssets.ROOT_ID, Fracturia.id(level == 0 ? "siftite" : "siftite_" + level));
	}

	/** Une arme : l'infobulle rappelle qu'elle arrache des âmes. */
	public static Item.Properties weapon() {
		return withHint("item.fracturia.siftite_weapon.hint");
	}

	/** Une pièce d'armure : l'infobulle rappelle ce que donne l'armure complète. */
	public static Item.Properties armor(ArmorType type) {
		return withHint("item.fracturia.siftite_armor.hint").humanoidArmor(ARMOR, type);
	}

	/** Des propriétés avec une ligne grise dans l'infobulle. */
	static Item.Properties withHint(String key, Object... values) {
		Component line = Component.translatable(key, values).withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false));
		return new Item.Properties().component(DataComponents.LORE, new ItemLore(List.of(line)));
	}

	/** Vrai si toute l'armure est en Siftite : l'ichor ne peut plus rien prendre. */
	public static boolean isFullyArmored(LivingEntity entity) {
		return entity.getItemBySlot(EquipmentSlot.HEAD).is(FracturiaItems.SIFTITE_HELMET)
			&& entity.getItemBySlot(EquipmentSlot.CHEST).is(FracturiaItems.SIFTITE_CHESTPLATE)
			&& entity.getItemBySlot(EquipmentSlot.LEGS).is(FracturiaItems.SIFTITE_LEGGINGS)
			&& entity.getItemBySlot(EquipmentSlot.FEET).is(FracturiaItems.SIFTITE_BOOTS);
	}
}
