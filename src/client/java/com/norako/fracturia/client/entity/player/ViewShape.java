package com.norako.fracturia.client.entity.player;

import com.norako.fracturia.client.entity.player.HeldShape.Grip;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Comment le jeu montre un objet à la première personne, en blocs, depuis la place qu'il lui donne : le même point serré que dans {@link HeldShape}. */
enum ViewShape {
	/** Tenus comme une épée. */
	BLADE(HeldShape.BLADE, new Grip(0.071, -0.116, -0.044, 0, 0.94, 0.342, 0, 0.342, -0.94)),
	/** Nourriture, boules de neige... */
	FLAT(HeldShape.BLADE, new Grip(0.071, -0.116, -0.044, 0, 0.94, 0.342, 0, 0.342, -0.94)),
	MACE(HeldShape.MACE, new Grip(0, -0.186, -0.086, 0, 0.94, 0.342, 0, 0.342, -0.94)),
	SPEAR(HeldShape.SPEAR, new Grip(0.196, -0.26, 0.076, 0, 0.985, -0.174, 0, -0.174, -0.985)),
	BOW(HeldShape.BOW, new Grip(0.071, 0.25, -0.103, 0, 0.94, 0.342, 0, 0.342, -0.94)),
	CROSSBOW(HeldShape.CROSSBOW, new Grip(0.045, 0.2, 0.219, 0.174, 0, -0.985, 0, 1, 0)),
	TRIDENT(HeldShape.TRIDENT, new Grip(0.312, -0.338, 0.164, 0, 0.906, -0.423, 0, 0.423, 0.906)),
	TRIDENT_THROWING(HeldShape.TRIDENT_THROWING, new Grip(0.312, -0.338, 0.164, 0, 0.906, -0.423, 0, 0.423, 0.906)),
	ROD(new Grip(-1, 4.669, 0.629, 0, -0.174, -0.985, 0, -0.985, 0.174), new Grip(0, -0.216, 0.165, 0, 0.94, -0.342, 0, 0.342, 0.94)),
	BLOCK(new Grip(-1, 6, -1, 0, 0, -1, 0, 1, 0), new Grip(0, -0.12, 0, 0, 1, 0, 0, 0, -1));

	private final Grip rightBody;
	private final Grip leftBody;
	private final Grip rightView;
	private final Grip leftView;

	ViewShape(HeldShape body, Grip view) {
		this(body.grip(false), body.grip(true), view);
	}

	ViewShape(Grip body, Grip view) {
		this(body, body.mirror(), view);
	}

	ViewShape(Grip rightBody, Grip leftBody, Grip view) {
		this.rightBody = rightBody;
		this.leftBody = leftBody;
		this.rightView = view;
		this.leftView = view.mirror();
	}

	/** Dans sa main, vu du coude, en pixels. */
	Grip body(boolean left) {
		return left ? leftBody : rightBody;
	}

	/** À l'écran, en blocs. */
	Grip view(boolean left) {
		return left ? leftView : rightView;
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
