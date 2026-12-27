package com.norako.fracturia.dimension.sift.entity;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.dimension.sift.entity.sprout.Sprout;
import com.norako.fracturia.registry.FracturiaAttachments;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Les deux renforts que le Sprout donne aux Sifters : le lien de vie, le temps qu'il dure, et la rage, pour toujours.
 * Les dégâts sont augmentés au moment du coup : globes, éclats et darts en profitent aussi.
 */
public final class SiftersBoost {
	private static final Identifier LINK = Fracturia.id("life_link");
	private static final Identifier RAGE = Fracturia.id("sprout_rage");

	private static final double LINK_SPEED = 0.30;
	private static final double LINK_HEALTH = 10.0;
	private static final float LINK_DAMAGE = 1.5F;

	private static final double RAGE_SPEED = 0.20;
	private static final double RAGE_HEALTH = 10.0;
	private static final float RAGE_DAMAGE = 1.3F;

	private SiftersBoost() {
	}

	/** Vrai pour les Sifters, et pas pour les autres familles du Sift : elles ne profitent d'aucun renfort. */
	public static boolean isSifter(Entity entity) {
		return entity instanceof SiftCreature && !(entity instanceof Humbler) && !(entity instanceof Sculker);
	}

	public static boolean isLinked(Entity sifter) {
		return sifter.hasAttached(FracturiaAttachments.LIFE_LINKED);
	}

	public static boolean isEnraged(Entity sifter) {
		return sifter.hasAttached(FracturiaAttachments.ENRAGED);
	}

	/** Le lien n'est pas sauvegardé : si le monde se ferme pendant qu'il dure, le Sifter revient sans lui. */
	public static void link(Mob sifter) {
		sifter.setAttached(FracturiaAttachments.LIFE_LINKED, true);
		add(sifter, LINK, LINK_SPEED, LINK_HEALTH, false);
	}

	public static void unlink(Mob sifter) {
		sifter.removeAttached(FracturiaAttachments.LIFE_LINKED);
		remove(sifter, Attributes.MOVEMENT_SPEED, LINK);
		remove(sifter, Attributes.FLYING_SPEED, LINK);
		remove(sifter, Attributes.MAX_HEALTH, LINK);
	}

	/** La rage ne se cumule pas : un Sifter déjà enragé le reste, sans devenir plus fort. */
	public static void enrage(Mob sifter) {
		if (isEnraged(sifter)) {
			return;
		}
		sifter.setAttached(FracturiaAttachments.ENRAGED, true);
		add(sifter, RAGE, RAGE_SPEED, RAGE_HEALTH, true);
		if (sifter instanceof Sprout sprout) {
			sprout.becomeEnraged();
		}
	}

	/** Par combien multiplier des dégâts, selon le Sifter qui les cause. */
	public static float damageMultiplier(DamageSource source) {
		Entity attacker = source.getEntity();
		if (attacker == null) {
			return 1.0F;
		}
		return (isLinked(attacker) ? LINK_DAMAGE : 1.0F) * (isEnraged(attacker) ? RAGE_DAMAGE : 1.0F);
	}

	private static void add(Mob sifter, Identifier id, double speed, double health, boolean forever) {
		add(sifter, Attributes.MOVEMENT_SPEED, new AttributeModifier(id, speed, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), forever);
		add(sifter, Attributes.FLYING_SPEED, new AttributeModifier(id, speed, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), forever);
		add(sifter, Attributes.MAX_HEALTH, new AttributeModifier(id, health, AttributeModifier.Operation.ADD_VALUE), forever);
		sifter.heal((float) health);
	}

	private static void add(Mob sifter, Holder<Attribute> attribute, AttributeModifier modifier, boolean forever) {
		AttributeInstance instance = sifter.getAttribute(attribute);
		if (instance == null) {
			return;
		}
		if (forever) {
			instance.addOrReplacePermanentModifier(modifier);
		} else {
			instance.addOrUpdateTransientModifier(modifier);
		}
	}

	private static void remove(Mob sifter, Holder<Attribute> attribute, Identifier id) {
		AttributeInstance instance = sifter.getAttribute(attribute);
		if (instance != null) {
			instance.removeModifier(id);
		}
	}
}
