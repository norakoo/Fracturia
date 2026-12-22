package com.norako.fracturia.client.entity.corruption;

import com.norako.fracturia.corruption.Corruption;
import com.norako.fracturia.corruption.revival.CorruptionRevival;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Vex;
import org.jspecify.annotations.Nullable;

/**
 * Apparence d'une créature corrompue, ou en train de l'être.
 *
 * @param texture remplace la texture normale
 * @param glow    partie qui brille dans le noir, dessinée par-dessus
 * @param outer     vêtements dessinés sur un second modèle (vagabond, squelette des marais), ou vent du breeze
 * @param outerGlow partie des vêtements qui brille
 * @param alpha   1 pour une créature corrompue ; pendant la résurrection, monte de 0 à 1
 */
public record CorruptedLook(Identifier texture, Identifier glow, Identifier outer, Identifier outerGlow, float alpha) {
	/** Range l'apparence dans l'état de rendu de la créature. */
	public static final RenderStateDataKey<CorruptedLook> KEY = RenderStateDataKey.create(() -> "fracturia:corrupted_look");

	/** {@code null} si la créature n'est pas corrompue ni en train de revivre, ou si sa variante n'a pas de texture. */
	public static @Nullable CorruptedLook of(LivingEntity entity, float partialTicks) {
		boolean corrupted = Corruption.isCorrupted(entity);
		if (!corrupted && !CorruptionRevival.isReviving(entity)) {
			return null;
		}
		float alpha = corrupted ? 1.0f : CorruptionRevival.progress(entity, partialTicks);
		String form = entity.isBaby() ? "_baby" : entity instanceof Vex vex && vex.isCharging() ? "_charging" : "";
		return Corruption.variantOf(entity.level(), entity.getType())
			.flatMap(variant -> variant.texture())
			.map(id -> new CorruptedLook(path(id, form), path(id, form + "_glow"),
				path(id, "_outer"), path(id, "_outer_glow"), alpha))
			.orElse(null);
	}

	/** L'apparence corrompue complète, ou {@code null} tant que la créature est normale ou en train de revivre. */
	public static @Nullable CorruptedLook complete(EntityRenderState state) {
		CorruptedLook look = state.getData(KEY);
		return look != null && look.alpha >= 1.0f ? look : null;
	}

	private static Identifier path(Identifier id, String suffix) {
		return id.withPath(name -> "textures/entity/corrupted/" + name + "/" + name + suffix + ".png");
	}
}
