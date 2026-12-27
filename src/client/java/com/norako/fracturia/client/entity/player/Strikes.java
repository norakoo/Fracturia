package com.norako.fracturia.client.entity.player;

import java.util.List;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BrushItem;
import net.minecraft.world.item.EggItem;
import net.minecraft.world.item.EnderEyeItem;
import net.minecraft.world.item.EnderpearlItem;
import net.minecraft.world.item.ExperienceBottleItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.SnowballItem;
import net.minecraft.world.item.ThrowablePotionItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.WindChargeItem;

/**
 * Les coups possibles avec un objet : le même geste en contient plusieurs, à la suite.
 *
 * @param aim       à quel point le coup suit son regard vers le haut ou le bas, de 0 à 1
 * @param otherHand ce que fait l'autre main
 */
record Strikes(Gesture gesture, double aim, OtherHand otherHand, List<Strike> all) {
	/** @param start début de l'élan ; @param impact le coup porte ; @param end il est revenu en garde */
	record Strike(double start, double impact, double end) {
		/** De -1 au début de l'élan à 0 à l'impact, puis à 1 de retour en garde. */
		double phase(double time) {
			return time < impact ? (time - impact) / (impact - start) : (time - impact) / (end - impact);
		}
	}

	enum OtherHand {
		/** Elle accompagne : en marchant, elle se balance presque normalement. */
		LOOSE,
		/** Elle a son propre rôle. */
		BUSY,
		/** Elle tient le même objet : elle reste dessus, où qu'il regarde. */
		JOINED
	}

	private static final double LEVEL = 0.6;

	private static final Strikes PICKAXE = tool(ToolGestures.PICKAXE, new Strike(0, 0.32, 0.74), new Strike(0.74, 1.06, 1.48), new Strike(1.48, 1.8, 2.22));
	private static final Strikes AXE = tool(ToolGestures.AXE, new Strike(0, 0.34, 0.74), new Strike(0.74, 1.08, 1.48), new Strike(1.48, 1.82, 2.22));
	private static final Strikes SHOVEL = tool(ToolGestures.SHOVEL, new Strike(0, 0.3, 1), new Strike(1, 1.3, 2));
	private static final Strikes HOE = tool(ToolGestures.HOE, new Strike(0, 0.34, 0.86), new Strike(0.86, 1.16, 1.36), new Strike(1.36, 1.56, 2.1));
	private static final Strikes SHEARS = tool(ToolGestures.SHEARS, new Strike(0, 0.36, 0.5), new Strike(0.5, 0.66, 0.85), new Strike(0.85, 1.28, 1.9));
	private static final Strikes LIGHTER = tool(ToolGestures.LIGHTER, new Strike(0.2, 0.52, 0.75), new Strike(1.05, 1.36, 2));
	private static final Strikes BRUSH = tool(ToolGestures.BRUSH, new Strike(0.3, 0.55, 0.9));
	private static final Strikes THROW = new Strikes(ToolGestures.THROW, 1, OtherHand.LOOSE, List.of(new Strike(0.34, 0.56, 1.1), new Strike(1.45, 1.86, 2.4)));
	private static final Strikes SWORD = tool(WeaponGestures.SWORD, new Strike(0, 0.31, 0.62), new Strike(0.62, 0.87, 1.15), new Strike(1.15, 1.49, 1.86),
		new Strike(1.9, 2.44, 3.1));
	private static final Strikes MACE = tool(WeaponGestures.MACE, new Strike(0, 0.44, 0.82), new Strike(0.82, 1.09, 1.55));
	private static final Strikes SPEAR = tool(WeaponGestures.SPEAR, new Strike(0, 0.36, 0.82), new Strike(0.82, 1.26, 1.66), new Strike(1.66, 2.16, 3));
	private static final Strikes TRIDENT = tool(WeaponGestures.TRIDENT, new Strike(0, 0.36, 0.75), new Strike(0.75, 1.25, 1.6), new Strike(1.55, 1.95, 2.5));
	private static final Strikes PLACE = tool(HandGestures.PLACE, new Strike(0.05, HandGestures.PLACED_TIME, 0.9));

	private static final Strike RIGHT_JAB = new Strike(0, 0.09, HandGestures.JAB_TIME);
	private static final Strike LEFT_JAB = new Strike(HandGestures.JAB_TIME, HandGestures.JAB_TIME + 0.09, 2 * HandGestures.JAB_TIME);
	/** Il casse un bloc à mains nues : les directs s'enchaînent. */
	private static final Strikes FISTS = new Strikes(HandGestures.FISTS, LEVEL, OtherHand.BUSY, List.of(RIGHT_JAB, LEFT_JAB));
	private static final Strikes ONE_FIST = tool(HandGestures.FISTS, RIGHT_JAB);

	private static final Strike STRAIGHT = new Strike(0, 0.24, 0.64);
	private static final Strike LEFT_STRAIGHT = new Strike(0.64, 0.88, 1.28);
	private static final Strike HOOK = new Strike(1.28, 1.54, 1.98);
	/** Un clic : un vrai coup de poing. */
	private static final Strikes PUNCH = new Strikes(HandGestures.PUNCH, LEVEL, OtherHand.BUSY, List.of(STRAIGHT, LEFT_STRAIGHT, HOOK));
	private static final Strikes ONE_PUNCH = tool(HandGestures.PUNCH, STRAIGHT, HOOK);

	/** Masse en plein saut : il l'abat à deux mains. */
	static final Strike SMASH = new Strike(2.62, WeaponGestures.SMASH_TIME, 3.98);
	/** Canne à pêche : il lance, il ferre. */
	static final Strike CAST = new Strike(0.2, 0.62, 1.2);
	static final Strike REEL = new Strike(2.6, 3, 4.1);

	private static Strikes tool(Gesture gesture, Strike... strikes) {
		return new Strikes(gesture, LEVEL, OtherHand.LOOSE, List.of(strikes));
	}

	/**
	 * @param touching  vrai s'il touche quelque chose avec le clic droit : une porte, un coffre...
	 * @param breaking  vrai s'il casse un bloc
	 * @param working   vrai s'il frappe sans s'arrêter, comme pour casser un bloc
	 * @param emptyHand vrai si son autre main est vide
	 */
	static Strikes of(ItemStack item, boolean touching, boolean breaking, boolean working, boolean emptyHand) {
		if (item.is(ItemTags.AXES)) {
			return AXE;
		}
		if (item.is(ItemTags.SHOVELS)) {
			return SHOVEL;
		}
		if (item.is(ItemTags.HOES)) {
			return HOE;
		}
		Strikes other = switch (item.getItem()) {
			case ShearsItem shears -> SHEARS;
			case FlintAndSteelItem lighter -> LIGHTER;
			case BrushItem brush -> BRUSH;
			case BlockItem block when !breaking -> PLACE;
			case SnowballItem snowball -> THROW;
			case EggItem egg -> THROW;
			case EnderpearlItem pearl -> THROW;
			case EnderEyeItem eye -> THROW;
			case ThrowablePotionItem potion -> THROW;
			case ExperienceBottleItem bottle -> THROW;
			case WindChargeItem charge -> THROW;
			default -> null;
		};
		if (other != null) {
			return other;
		}
		if (touching) {
			return PLACE;
		}
		if (item.is(ItemTags.PICKAXES)) {
			return PICKAXE;
		}
		if (item.is(ItemTags.SWORDS)) {
			return SWORD;
		}
		if (item.is(ItemTags.SPEARS)) {
			return SPEAR;
		}
		return switch (item.getItem()) {
			case MaceItem mace -> MACE;
			case TridentItem trident -> TRIDENT;
			default -> {
				boolean both = item.isEmpty() && emptyHand;
				yield working ? both ? FISTS : ONE_FIST : both ? PUNCH : ONE_PUNCH;
			}
		};
	}
}
