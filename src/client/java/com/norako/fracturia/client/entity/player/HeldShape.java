package com.norako.fracturia.client.entity.player;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.SpyglassItem;
import net.minecraft.world.item.TridentItem;
import org.joml.Matrix3d;
import org.joml.Vector3d;
import org.jspecify.annotations.Nullable;

/**
 * Comment le jeu tient un objet, vu depuis le coude, en pixels : le point serré par la main, vers où pointe l'objet, et vers où
 * regarde son tranchant.
 */
enum HeldShape {
	BLADE(new Grip(-1, 4.331, 0.629, 0, 0.1736, -0.9848, 0, 0.9848, 0.1736), new Grip(1, 4.331, 0.629, 0, 0.1736, -0.9848, 0, 0.9848, 0.1736)),
	MACE(new Grip(-1, 3.772, 0.964, 0, 0.1736, -0.9848, 0, 0.9848, 0.1736), new Grip(1, 3.772, 0.964, 0, 0.1736, -0.9848, 0, 0.9848, 0.1736)),
	SPEAR(new Grip(-1, 4, 3.814, 0, 0, -1, 0, -1, 0), new Grip(1, 4, 3.814, 0, 0, -1, 0, -1, 0)),
	BOW(new Grip(-0.102, 7.324, -0.088, 0.173, -0.0845, -0.9813, -0.0151, 0.996, -0.0885),
		new Grip(0.102, 7.324, -0.088, -0.173, -0.0845, -0.9813, 0.0151, 0.996, -0.0885)),
	/** Vers le carreau ; le dessus du fût. */
	CROSSBOW(new Grip(-2.176, 5.926, -2.1, -0.2588, 0.9659, 0, 0, 0, -1), new Grip(2.176, 5.926, -2.1, 0.2588, 0.9659, 0, 0, 0, -1)),
	TRIDENT(new Grip(-1.072, 5.072, 2, 0, 0, -1, -0.5, 0.866, 0), new Grip(1.072, 4.928, 2, 0, 0, -1, -0.5, -0.866, 0)),
	/** Le jeu retourne le trident dès que le joueur s'apprête à le lancer. */
	TRIDENT_THROWING(new Grip(-1, 5, -6, 0, 0, 1, 0, -1, 0), new Grip(1, 5, -6, 0, 0, 1, 0, 1, 0)),
	SHIELD(new Grip(0, 2, 0, -1, 0, 0, 0, 0, -1), new Grip(0, 2, 0, 1, 0, 0, 0, 0, -1)),
	SHIELD_BLOCKING(new Grip(-0.112, 4.217, 2.097, -0.4226, 0.6409, -0.6409, 0, -0.7071, -0.7071),
		new Grip(0.611, 4.498, 1.316, 0.4226, 0.6409, -0.6409, 0, -0.7071, -0.7071)),
	/** Vers le gros bout de la longue-vue. */
	SPYGLASS(new Grip(-1, 6, 0.1, 0, 0, 1, -1, 0, 0), new Grip(1, 6, 0.1, 0, 0, 1, -1, 0, 0));

	record Grip(Vector3d point, Vector3d direction, Vector3d edge) {
		Grip(double x, double y, double z, double dirX, double dirY, double dirZ, double edgeX, double edgeY, double edgeZ) {
			this(new Vector3d(x, y, z), new Vector3d(dirX, dirY, dirZ), new Vector3d(edgeX, edgeY, edgeZ));
		}

		Grip mirror() {
			return new Grip(-point.x, point.y, point.z, -direction.x, direction.y, direction.z, -edge.x, edge.y, edge.z);
		}

		/** Les trois axes de l'objet : sa pointe, son tranchant, son plat. */
		Matrix3d axes() {
			Vector3d way = new Vector3d(direction).normalize();
			Vector3d side = new Vector3d(edge).fma(-edge.dot(way), way).normalize();
			return new Matrix3d(way, side, new Vector3d(way).cross(side));
		}
	}

	private final Grip right;
	private final Grip left;

	HeldShape(Grip right, Grip left) {
		this.right = right;
		this.left = left;
	}

	Grip grip(boolean leftHand) {
		return leftHand ? left : right;
	}

	/** @param using vrai s'il se sert de cet objet en ce moment */
	static @Nullable HeldShape of(ItemStack item, boolean using) {
		if (item.is(ItemTags.SWORDS)) {
			return BLADE;
		}
		if (item.is(ItemTags.SPEARS)) {
			return SPEAR;
		}
		return switch (item.getItem()) {
			case MaceItem mace -> MACE;
			case BowItem bow -> BOW;
			case CrossbowItem crossbow -> CROSSBOW;
			case TridentItem trident -> using ? TRIDENT_THROWING : TRIDENT;
			case ShieldItem shield -> using ? SHIELD_BLOCKING : SHIELD;
			case SpyglassItem spyglass -> SPYGLASS;
			default -> null;
		};
	}
}
