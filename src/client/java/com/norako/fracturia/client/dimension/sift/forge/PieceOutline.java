package com.norako.fracturia.client.dimension.sift.forge;

import com.norako.fracturia.dimension.sift.item.SiftiteTuning;
import java.util.stream.IntStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * Le contour en pointillé de la future pièce, lu dans sa texture.
 */
final class PieceOutline {
	/** Un pixel sur trois. */
	private static final int DASH = 3;

	private PieceOutline() {
	}

	/** Les pixels du contour (y * taille + x), pour un dessin de cette taille. */
	static int[] of(ItemStack piece, int size) {
		Identifier item = BuiltInRegistries.ITEM.getKey(piece.getItem());
		int level = SiftiteTuning.levelOf(piece);
		Identifier texture = item.withPath(path -> "item/sift/" + path + (level > 0 ? "_" + level : ""));
		SpriteContents sprite = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.ITEMS).getSprite(texture).contents();
		return IntStream.range(0, size * size)
			.filter(pixel -> {
				int x = pixel % size;
				int y = pixel / size;
				return (x + y) % DASH == 0 && isSolid(sprite, x, y, size)
					&& !(isSolid(sprite, x - 1, y, size) && isSolid(sprite, x + 1, y, size) && isSolid(sprite, x, y - 1, size) && isSolid(sprite, x, y + 1, size));
			})
			.toArray();
	}

	private static boolean isSolid(SpriteContents sprite, int x, int y, int size) {
		return x >= 0 && y >= 0 && x < size && y < size && !sprite.isTransparent(0, x * sprite.width() / size, y * sprite.height() / size);
	}
}
