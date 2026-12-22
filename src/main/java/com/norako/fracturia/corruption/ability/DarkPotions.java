package com.norako.fracturia.corruption.ability;

import com.norako.fracturia.corruption.Corruption;
import com.norako.fracturia.corruption.variant.CorruptionAbility;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;

/** Potions de la sorcière corrompue : effets un niveau au-dessus, donc deux fois plus forts, et Obscurité. */
public final class DarkPotions {
	/** Bleu nuit du Sculk. */
	private static final int COLOR = 0x0A5562;

	private DarkPotions() {
	}

	/** La potion lancée sur un ennemi, ou la même si la créature n'a pas cette capacité. */
	public static ItemStack darken(Mob thrower, ItemStack potion) {
		PotionContents contents = potion.get(DataComponents.POTION_CONTENTS);
		if (contents == null || !Corruption.hasAbility(thrower, CorruptionAbility.DARK_POTIONS)) {
			return potion;
		}
		List<MobEffectInstance> effects = new ArrayList<>();
		for (MobEffectInstance effect : contents.getAllEffects()) {
			// Les dégâts immédiats sont déjà doublés comme tous les dégâts à distance des créatures corrompues.
			int level = effect.getEffect().value().isInstantaneous() ? effect.getAmplifier() : effect.getAmplifier() + 1;
			effects.add(new MobEffectInstance(effect.getEffect(), effect.getDuration(), level));
		}
		effects.add(new MobEffectInstance(MobEffects.DARKNESS, Corruption.DARKNESS_TICKS));
		potion.set(DataComponents.POTION_CONTENTS, new PotionContents(Optional.empty(), Optional.of(COLOR), effects, Optional.empty()));
		return potion;
	}
}
