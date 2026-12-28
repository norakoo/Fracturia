package com.norako.fracturia.client.dimension.sift.forge;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.Equippable;

/**
 * Une ligne de ce que la pièce gagne, par exemple « Dégâts 7 → 10 ».
 */
record ForgeGain(Component label, String before, String after) {
	private static final String ARROW = "→";
	private static final int GAP = 4;
	/** Les dégâts d'un joueur à main nue, que l'infobulle du jeu compte aussi. */
	private static final double FIST_DAMAGE = 1.0;

	/** Tout ce qui change entre les deux versions, et rien d'autre. */
	static List<ForgeGain> between(ItemStack before, ItemStack after, String language) {
		NumberFormat format = NumberFormat.getInstance(Locale.forLanguageTag(language.replace('_', '-')));
		format.setGroupingUsed(false);
		format.setMaximumFractionDigits(1);
		List<ForgeGain> gains = new ArrayList<>();
		Equippable equippable = after.get(DataComponents.EQUIPPABLE);
		if (equippable == null) {
			add(gains, "damage", "", format, attribute(before, Attributes.ATTACK_DAMAGE, FIST_DAMAGE, EquipmentSlot.MAINHAND),
				attribute(after, Attributes.ATTACK_DAMAGE, FIST_DAMAGE, EquipmentSlot.MAINHAND));
		} else {
			EquipmentSlot slot = equippable.slot();
			add(gains, "armor", "", format, attribute(before, Attributes.ARMOR, 0.0, slot), attribute(after, Attributes.ARMOR, 0.0, slot));
			add(gains, "toughness", "", format, attribute(before, Attributes.ARMOR_TOUGHNESS, 0.0, slot), attribute(after, Attributes.ARMOR_TOUGHNESS, 0.0, slot));
			// Deux points de vie font un cœur.
			add(gains, "hearts", "+", format, attribute(before, Attributes.MAX_HEALTH, 0.0, slot) / 2.0, attribute(after, Attributes.MAX_HEALTH, 0.0, slot) / 2.0);
		}
		add(gains, "durability", "", format, before.getMaxDamage(), after.getMaxDamage());
		return gains;
	}

	private static double attribute(ItemStack stack, Holder<Attribute> attribute, double base, EquipmentSlot slot) {
		return stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).compute(attribute, base, slot);
	}

	private static void add(List<ForgeGain> gains, String key, String sign, NumberFormat format, double before, double after) {
		if (Math.abs(before - after) > 1.0E-4) {
			gains.add(new ForgeGain(Component.translatable("container.fracturia.soul_forge." + key), sign + format.format(before), sign + format.format(after)));
		}
	}

	int width(Font font) {
		return font.width(label) + GAP + font.width(before) + GAP + font.width(ARROW) + GAP + font.width(after);
	}

	void extract(GuiGraphicsExtractor graphics, Font font, int x, int y, int labelColor, int beforeColor, int arrowColor, int afterColor) {
		graphics.text(font, label, x, y, labelColor);
		int cursor = x + font.width(label) + GAP;
		graphics.text(font, before, cursor, y, beforeColor);
		cursor += font.width(before) + GAP;
		graphics.text(font, ARROW, cursor, y, arrowColor);
		graphics.text(font, after, cursor + font.width(ARROW) + GAP, y, afterColor);
	}
}
