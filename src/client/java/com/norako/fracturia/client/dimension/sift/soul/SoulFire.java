package com.norako.fracturia.client.dimension.sift.soul;

import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.resources.Identifier;

/** Les flammes bleues de ceux qui ont la Soulsickness : celles du feu normal, avec les images du feu des âmes. */
public final class SoulFire {
	/** Vrai quand la créature à dessiner brûle du feu des âmes. */
	public static final RenderStateDataKey<Boolean> BURNING = RenderStateDataKey.create(() -> "Fracturia soul fire");

	public static final SpriteId SPRITE_0 = new SpriteId(TextureAtlas.LOCATION_BLOCKS, Identifier.withDefaultNamespace("block/soul_fire_0"));
	public static final SpriteId SPRITE_1 = new SpriteId(TextureAtlas.LOCATION_BLOCKS, Identifier.withDefaultNamespace("block/soul_fire_1"));

	private SoulFire() {
	}
}
