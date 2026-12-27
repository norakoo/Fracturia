package com.norako.fracturia.client.entity.player;

import com.norako.fracturia.client.entity.player.HeldShape.Grip;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.InstrumentItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/** Comment le jeu montre un objet à la première personne, en blocs, depuis la place qu'il lui donne : le même point serré que dans {@link HeldShape}. */
enum ViewShape {
	/** Tenus comme une épée. */
	BLADE(new Grip(0.071, -0.116, -0.044, 0, 0.94, 0.342, 0, 0.342, -0.94)),
	/** Nourriture, boules de neige, torches... : par le bas de l'image. */
	FLAT(new Grip(0.071, 0.008, 0.16, 0, 0.906, -0.423, 0, -0.423, -0.906)),
	/** La corne dans laquelle il souffle : par son milieu, le pavillon devant. */
	HORN(new Grip(-0.056, -0.377, -0.459, 0.05, 0.996, 0.071, -0.571, 0.087, -0.816)),
	MACE(new Grip(0, -0.186, -0.086, 0, 0.94, 0.342, 0, 0.342, -0.94)),
	SPEAR(new Grip(0.196, -0.26, 0.076, 0, 0.985, -0.174, 0, -0.174, -0.985)),
	BOW(new Grip(0.071, 0.25, -0.103, 0, 0.94, 0.342, 0, 0.342, -0.94)),
	CROSSBOW(new Grip(0.045, 0.2, 0.219, 0.174, 0, -0.985, 0, 1, 0)),
	TRIDENT(new Grip(0.312, -0.338, 0.164, 0, 0.906, -0.423, 0, 0.423, 0.906)),
	TRIDENT_THROWING(new Grip(0.312, -0.338, 0.164, 0, 0.906, -0.423, 0, 0.423, 0.906)),
	ROD(new Grip(0, -0.216, 0.165, 0, 0.94, -0.342, 0, 0.342, 0.94)),
	BLOCK(new Grip(0, -0.12, 0, 0, 1, 0, 0, 0, -1));

	/** Ils n'ont pas de durabilité, mais on les tient quand même par le bout. */
	private static final Set<Item> STICKS = Set.of(Items.STICK, Items.BONE, Items.BLAZE_ROD, Items.BREEZE_ROD);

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
			if (using && item.getItem() instanceof InstrumentItem) {
				return HORN;
			}
			if (item.getItem() instanceof FishingRodItem) {
				return ROD;
			}
			if (item.getItem() instanceof BlockItem) {
				return solid(item) ? BLOCK : FLAT;
			}
			boolean handle = item.isDamageableItem() && !item.has(DataComponents.EQUIPPABLE) && !item.is(Items.FLINT_AND_STEEL);
			return handle || STICKS.contains(item.getItem()) ? BLADE : FLAT;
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

	/** Vrai pour un bloc en volume ; faux pour une torche, une porte ou une fleur, que le jeu montre à plat. */
	private static boolean solid(ItemStack item) {
		Minecraft minecraft = Minecraft.getInstance();
		ItemStackRenderState model = new ItemStackRenderState();
		minecraft.getItemModelResolver().updateForTopItem(model, item, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, minecraft.level, minecraft.player, 0);
		return model.usesBlockLight();
	}
}
