package com.norako.fracturia.corruption.variant;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/** Capacités qu'une créature corrompue peut recevoir, listées dans le champ {@code abilities} de son JSON. */
public enum CorruptionAbility implements StringRepresentable {
	/** Ses coups et ses projectiles plongent la cible dans l'Obscurité, comme le Warden. */
	DARKNESS("darkness"),
	/** Elle entend les vibrations et repère les joueurs à travers les murs, sauf s'ils s'accroupissent. */
	HEARING("hearing"),
	/** Elle crie au début d'un combat et appelle les créatures corrompues proches. */
	CALL("call"),
	/** Son explosion est multipliée par ses dégâts et laisse du Sculk (creeper). */
	SCULK_BLAST("sculk_blast"),
	/** Elle tire de loin une toile qui fixe sa cible sur place (araignées). */
	WEB_SHOT("web_shot"),
	/** Elle attaque les joueurs sans avoir été provoquée. */
	AGGRESSIVE("aggressive"),
	/** Un joueur qui la regarde est plongé dans l'Obscurité (Enderman). */
	DARK_GAZE("dark_gaze"),
	/** Elle ne craint plus l'eau (Enderman). */
	WATERPROOF("waterproof"),
	/** Ses potions ont des effets deux fois plus forts et donnent l'Obscurité (sorcière). */
	DARK_POTIONS("dark_potions");

	public static final Codec<CorruptionAbility> CODEC = StringRepresentable.fromEnum(CorruptionAbility::values);

	private final String id;

	CorruptionAbility(String id) {
		this.id = id;
	}

	@Override
	public String getSerializedName() {
		return id;
	}
}
