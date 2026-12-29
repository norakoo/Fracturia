package com.norako.fracturia.registry;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.dimension.sift.soul.Soulsickness;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Registre des effets de Fracturia.
 */
public final class FracturiaEffects {
	/** Englué dans une toile corrompue : impossible de marcher, de sauter ou d'être repoussé. */
	public static final Holder<MobEffect> WEBBED = register("webbed", new MobEffect(MobEffectCategory.HARMFUL, 0x9DD8DF) { }
		.addAttributeModifier(Attributes.MOVEMENT_SPEED, Fracturia.id("effect.webbed"), -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
		.addAttributeModifier(Attributes.JUMP_STRENGTH, Fracturia.id("effect.webbed"), -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
		.addAttributeModifier(Attributes.KNOCKBACK_RESISTANCE, Fracturia.id("effect.webbed"), 1.0, AttributeModifier.Operation.ADD_VALUE));

	/** Le mal des âmes, attrapé dans la piscine d'un Scavenger. */
	public static final Holder<MobEffect> SOULSICKNESS = register("soulsickness", new Soulsickness());

	/** Sous une couche de baume de chitine : ni poison ni faiblesse (voir SiftRemedies). */
	public static final Holder<MobEffect> CHITIN_WARD = register("chitin_ward", new MobEffect(MobEffectCategory.BENEFICIAL, 0xE8C9A0) { });

	private FracturiaEffects() {
	}

	private static Holder<MobEffect> register(String name, MobEffect effect) {
		return Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, Fracturia.id(name), effect);
	}

	/** Force le chargement de la classe, donc l'enregistrement des effets. */
	public static void register() {
	}
}
