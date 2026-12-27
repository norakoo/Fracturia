package com.norako.fracturia.client.entity.player;

import com.norako.fracturia.client.entity.player.HeldShape.Grip;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Comment le jeu montre un objet à la première personne, en blocs, depuis la place qu'il lui donne : le même point serré que dans {@link HeldShape}. */
enum ViewShape {
	/** Tenus comme une épée. */
	BLADE(new Grip(0.071, -0.116, -0.044, 0, 0.94, 0.342, 0, 0.342, -0.94)),
	/** Nourriture, boules de neige... */
	FLAT(new Grip(0.071, -0.116, -0.044, 0, 0.94, 0.342, 0, 0.342, -0.94)),
	MACE(new Grip(0, -0.186, -0.086, 0, 0.94, 0.342, 0, 0.342, -0.94)),
	SPEAR(new Grip(0.196, -0.26, 0.076, 0, 0.985, -0.174, 0, -0.174, -0.985)),
	BOW(new Grip(0.071, 0.25, -0.103, 0, 0.94, 0.342, 0, 0.342, -0.94)),
	CROSSBOW(new Grip(0.045, 0.2, 0.219, 0.174, 0, -0.985, 0, 1, 0)),
	TRIDENT(new Grip(0.312, -0.338, 0.164, 0, 0.906, -0.423, 0, 0.423, 0.906)),
	TRIDENT_THROWING(new Grip(0.312, -0.338, 0.164, 0, 0.906, -0.423, 0, 0.423, 0.906)),
	ROD(new Grip(0, -0.216, 0.165, 0, 0.94, -0.342, 0, 0.342, 0.94)),
	BLOCK(new Grip(0, -0.12, 0, 0, 1, 0, 0, 0, -1));

	private final Grip right;
	private final Grip left;

	ViewShape(Grip right) {
		this.right = right;
		this.left = right.mirror();
	}

	Grip view(boolean leftHand) {
		return leftHand ? left : right;
	}

	/** @return null si le jeu garde son propre geste : bouclier, longue-vue */
	static @Nullable ViewShape of(ItemStack item, boolean using) {
		HeldShape shape = HeldShape.of(item, using);
		if (shape == null) {
			return item.getItem() instanceof FishingRodItem ? ROD : item.getItem() instanceof BlockItem ? BLOCK : item.isDamageableItem() ? BLADE : FLAT;
		}
		return switch (shape) {
			case BLADE -> BLADE;
			case MACE -> MACE;
			case SPEAR -> SPEAR;
			case BOW -> BOW;
			case CROSSBOW -> CROSSBOW;
			case TRIDENT -> TRIDENT;
			case TRIDENT_THROWING -> TRIDENT_THROWING;
			case SHIELD, SHIELD_BLOCKING, SPYGLASS -> null;
		};
	}
}
