package com.norako.fracturia.dimension.sift.item;

import com.norako.fracturia.registry.FracturiaEffects;
import net.fabricmc.fabric.api.entity.event.v1.effect.ServerMobEffectEvents;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.item.consume_effects.RemoveStatusEffectsConsumeEffect;

/** Les remèdes tirés des créatures du Sift : la fiole de nectar et le baume de chitine. */
public final class SiftRemedies {
	private static final int STACK_SIZE = 16;
	private static final float DRINK_SECONDS = 1.6F;
	private static final float SPREAD_SECONDS = 1.2F;
	/** Au niveau II, les soins instantanés rendent 4 cœurs. */
	private static final int NECTAR_LEVEL = 1;
	private static final int BALM_TICKS = 60 * 20;

	private SiftRemedies() {
	}

	/** Rend 4 cœurs d'un coup. */
	public static Item.Properties nectar() {
		return remedy(Consumables.defaultDrink()
			.consumeSeconds(DRINK_SECONDS)
			.sound(SoundEvents.HONEY_DRINK)
			.onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.INSTANT_HEALTH, 1, NECTAR_LEVEL)))
			.build());
	}

	/** Enlève le poison et la faiblesse, puis en protège une minute. */
	public static Item.Properties balm() {
		return remedy(Consumables.defaultDrink()
			.consumeSeconds(SPREAD_SECONDS)
			.sound(SoundEvents.HONEY_DRINK)
			.onConsume(new RemoveStatusEffectsConsumeEffect(HolderSet.direct(MobEffects.POISON, MobEffects.WEAKNESS)))
			.onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(FracturiaEffects.CHITIN_WARD, BALM_TICKS)))
			.build());
	}

	private static Item.Properties remedy(Consumable consumable) {
		return new Item.Properties().stacksTo(STACK_SIZE).component(DataComponents.CONSUMABLE, consumable).usingConvertsTo(Items.GLASS_BOTTLE);
	}

	/** Sous l'effet du baume, le poison et la faiblesse ne prennent plus. */
	public static void register() {
		ServerMobEffectEvents.ALLOW_ADD.register((effect, entity, context) -> !entity.hasEffect(FracturiaEffects.CHITIN_WARD)
			|| !effect.is(MobEffects.POISON) && !effect.is(MobEffects.WEAKNESS));
	}
}
