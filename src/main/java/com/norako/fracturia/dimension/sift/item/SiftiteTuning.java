package com.norako.fracturia.dimension.sift.item;

import com.mojang.serialization.Codec;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.registry.FracturiaDataComponents;
import io.netty.buffer.ByteBuf;
import java.util.function.Consumer;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.TooltipProvider;
import net.minecraft.world.item.equipment.Equippable;

/**
 * L'accord d'une pièce en Siftite, de I à III. Chaque niveau ajoute des dégâts aux outils et aux armes,
 * et de la vie aux pièces d'armure. Une pièce qui sort de la forge n'a pas encore d'accord.
 */
public record SiftiteTuning(int level) implements TooltipProvider {
	public static final int MAX_LEVEL = 3;
	private static final double DAMAGE_PER_LEVEL = 1.0;
	/** Un demi-cœur. */
	private static final double HEALTH_PER_LEVEL = 1.0;
	private static final int TEXT_COLOR = 0x8BE0EC;

	public static final Codec<SiftiteTuning> CODEC = Codec.intRange(1, MAX_LEVEL).xmap(SiftiteTuning::new, SiftiteTuning::level);
	public static final StreamCodec<ByteBuf, SiftiteTuning> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(SiftiteTuning::new, SiftiteTuning::level);

	public SiftiteTuning {
		level = Mth.clamp(level, 1, MAX_LEVEL);
	}

	/** Le niveau d'une pièce : 0 si elle n'est pas accordée. */
	public static int levelOf(ItemStack stack) {
		SiftiteTuning tuning = stack.get(FracturiaDataComponents.SIFTITE_TUNING);
		return tuning == null ? 0 : tuning.level();
	}

	/** Accorde la pièce au niveau donné. On repart toujours des réglages de l'objet : rien ne se cumule par erreur. */
	public static void apply(ItemStack stack, int level) {
		stack.set(FracturiaDataComponents.SIFTITE_TUNING, new SiftiteTuning(level));
		ItemAttributeModifiers base = stack.getPrototype().getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
		Equippable equippable = stack.getPrototype().get(DataComponents.EQUIPPABLE);
		if (equippable == null) {
			stack.set(DataComponents.ATTRIBUTE_MODIFIERS, sharpened(base, level));
			return;
		}
		EquipmentSlot slot = equippable.slot();
		stack.set(DataComponents.ATTRIBUTE_MODIFIERS, base.withModifierAdded(Attributes.MAX_HEALTH,
			new AttributeModifier(Fracturia.id("siftite_tuning." + slot.getName()), HEALTH_PER_LEVEL * level, AttributeModifier.Operation.ADD_VALUE),
			EquipmentSlotGroup.bySlot(slot)));
		stack.set(DataComponents.EQUIPPABLE, Equippable.builder(slot).setEquipSound(equippable.equipSound()).setAsset(SiftiteEquipment.look(level)).build());
	}

	private static ItemAttributeModifiers sharpened(ItemAttributeModifiers base, int level) {
		ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder();
		for (ItemAttributeModifiers.Entry entry : base.modifiers()) {
			AttributeModifier modifier = entry.modifier();
			if (modifier.is(Item.BASE_ATTACK_DAMAGE_ID)) {
				modifier = new AttributeModifier(modifier.id(), modifier.amount() + DAMAGE_PER_LEVEL * level, modifier.operation());
			}
			builder.add(entry.attribute(), modifier, entry.slot(), entry.display());
		}
		return builder.build();
	}

	/** « Accord II » dans l'infobulle. */
	@Override
	public void addToTooltip(Item.TooltipContext context, Consumer<Component> consumer, TooltipFlag flag, DataComponentGetter components) {
		consumer.accept(Component.translatable("item.fracturia.siftite_tuning", numeral(level)).withColor(TEXT_COLOR));
	}

	/** Le niveau en chiffres romains. */
	public static Component numeral(int level) {
		return Component.translatable("enchantment.level." + level);
	}
}
