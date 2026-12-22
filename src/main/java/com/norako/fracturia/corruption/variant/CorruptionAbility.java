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
	CALL("call");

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
