package com.norako.fracturia.client.corruption;

import com.norako.fracturia.corruption.Corruption;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

/**
 * Apparence d'une créature corrompue.
 *
 * @param texture remplace la texture normale
 * @param glow    partie qui brille dans le noir, dessinée par-dessus
 */
public record CorruptedLook(Identifier texture, Identifier glow) {
	/** Range l'apparence dans l'état de rendu de la créature. */
	public static final RenderStateDataKey<CorruptedLook> KEY = RenderStateDataKey.create(() -> "fracturia:corrupted_look");

	/** {@code null} si la créature n'est pas corrompue, ou si sa variante n'a pas de texture. */
	public static @Nullable CorruptedLook of(LivingEntity entity) {
		if (!Corruption.isCorrupted(entity)) {
			return null;
		}
		String age = entity.isBaby() ? "_baby" : "";
		return Corruption.variantOf(entity.level(), entity.getType())
			.flatMap(variant -> variant.texture())
			.map(id -> new CorruptedLook(path(id, age), path(id, age + "_glow")))
			.orElse(null);
	}

	private static Identifier path(Identifier id, String suffix) {
		return id.withPath(name -> "textures/entity/corrupted/" + name + suffix + ".png");
	}
}
