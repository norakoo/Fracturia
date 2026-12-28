package com.norako.fracturia.dimension.sift.forge;

import com.norako.fracturia.dimension.sift.item.SiftiteTuning;
import com.norako.fracturia.registry.FracturiaItems;
import java.util.Map;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Ce que la Forge d'âmes peut faire d'une pièce, et à quel prix.
 *
 * @param result la pièce obtenue, avec ses enchantements
 * @param level son accord : 0 quand la Résonite devient de la Siftite
 * @param souls les âmes demandées
 * @param shards les éclats de Siftite demandés
 */
public record SoulForging(ItemStack result, int level, int souls, int shards) {
	/** Pour passer de la Résonite à la Siftite, puis pour chaque accord de I à III. */
	private static final int[] SOULS = {25, 25, 50, 75};
	private static final int[] SHARDS = {3, 2, 4, 6};

	private static final Map<Item, Item> UPGRADES = Map.of(
		FracturiaItems.RESONITE_SWORD, FracturiaItems.SIFTITE_SWORD,
		FracturiaItems.RESONITE_SPEAR, FracturiaItems.SIFTITE_SPEAR,
		FracturiaItems.RESONITE_AXE, FracturiaItems.SIFTITE_AXE,
		FracturiaItems.RESONITE_PICKAXE, FracturiaItems.SIFTITE_PICKAXE,
		FracturiaItems.RESONITE_SHOVEL, FracturiaItems.SIFTITE_SHOVEL,
		FracturiaItems.RESONITE_HOE, FracturiaItems.SIFTITE_HOE,
		FracturiaItems.RESONITE_HELMET, FracturiaItems.SIFTITE_HELMET,
		FracturiaItems.RESONITE_CHESTPLATE, FracturiaItems.SIFTITE_CHESTPLATE,
		FracturiaItems.RESONITE_LEGGINGS, FracturiaItems.SIFTITE_LEGGINGS,
		FracturiaItems.RESONITE_BOOTS, FracturiaItems.SIFTITE_BOOTS);

	/** Vrai si la forge connaît cette pièce, même quand elle ne peut plus l'améliorer. */
	public static boolean accepts(ItemStack piece) {
		return UPGRADES.containsKey(piece.getItem()) || isSiftite(piece);
	}

	public static boolean isSiftite(ItemStack piece) {
		return UPGRADES.containsValue(piece.getItem());
	}

	/** La prochaine étape de cette pièce, ou null si elle est déjà parfaite (ou inconnue). */
	public static @Nullable SoulForging next(ItemStack piece) {
		Item siftite = UPGRADES.get(piece.getItem());
		if (siftite != null) {
			return new SoulForging(piece.transmuteCopy(siftite), 0, SOULS[0], SHARDS[0]);
		}
		int level = SiftiteTuning.levelOf(piece) + 1;
		if (!isSiftite(piece) || level > SiftiteTuning.MAX_LEVEL) {
			return null;
		}
		ItemStack result = piece.copy();
		SiftiteTuning.apply(result, level);
		return new SoulForging(result, level, SOULS[level], SHARDS[level]);
	}
}
