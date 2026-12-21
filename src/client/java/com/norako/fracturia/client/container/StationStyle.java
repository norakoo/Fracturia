package com.norako.fracturia.client.container;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.client.inventory.PlayerPedestal;
import com.norako.fracturia.client.ui.UiRect;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Détails propres à chaque station de travail, posés par-dessus le décor commun de
 * {@link ContainerStyle} : l'objet de la station dans son halo (enclume, meule, table de
 * forgeron), le « + » doré de l'enclume, le champ du nom, la croix d'erreur posée sur la flèche
 * et la fenêtre du mannequin de la table de forgeron.
 */
public final class StationStyle {
	private static final Identifier GLOW = Fracturia.id("textures/gui/firmament/glow.png");
	private static final int GLOW_TEXTURE = 64;
	private static final int GLOW_COLOR = 0x8C6FE0;
	private static final int GOLD = 0xFFF3D68A;
	private static final int GOLD_DARK = 0xFF8A6A2E;
	/** Flèche éteinte (celle des fours, vide). */
	private static final Identifier ARROW_OFF = Fracturia.id("inventory/burn_arrow_back");
	private static final int ERROR_RED = 0xFFE0485A;
	private static final int ERROR_DARK = 0xFF3A0A14;

	private static final ItemStack ANVIL = new ItemStack(Items.ANVIL);
	private static final ItemStack GRINDSTONE = new ItemStack(Items.GRINDSTONE);
	private static final ItemStack SMITHING_TABLE = new ItemStack(Items.SMITHING_TABLE);

	private StationStyle() {
	}

	/** Index de la case résultat quand elle n'est pas une {@code ResultSlot} de Minecraft, sinon -1. */
	public static int resultSlot(AbstractContainerMenu menu) {
		if (menu instanceof ItemCombinerMenu combiner) {
			return combiner.getResultSlot();
		}
		if (menu instanceof GrindstoneMenu) {
			return GrindstoneMenu.RESULT_SLOT;
		}
		return -1;
	}

	/** Les détails de la station, après les cases et la flèche. */
	public static void extract(GuiGraphicsExtractor graphics, AbstractContainerMenu menu, int left, int top) {
		if (menu instanceof AnvilMenu) {
			stationIcon(graphics, ANVIL, left + 24, top + 18);
			plus(graphics, left + 59, top + 55);
		} else if (menu instanceof GrindstoneMenu grindstone) {
			stationIcon(graphics, GRINDSTONE, left + 18, top + 30);
			if ((grindstone.getSlot(0).hasItem() || grindstone.getSlot(1).hasItem()) && !grindstone.getSlot(GrindstoneMenu.RESULT_SLOT).hasItem()) {
				error(graphics);
			}
		} else if (menu instanceof SmithingMenu) {
			stationIcon(graphics, SMITHING_TABLE, left + 18, top + 17);
			// Le mannequin est dessiné ensuite par Minecraft, dans cette fenêtre.
			PlayerPedestal.extract(graphics, new UiRect(left + 121, top + 20, 40, 60), PlayerPedestal.SMALL);
		}
	}

	/**
	 * Croix rouge posée sur la flèche quand la combinaison est impossible (à la place de l'icône
	 * d'erreur de Minecraft, dessinée pour sa propre flèche).
	 */
	public static void error(GuiGraphicsExtractor graphics) {
		int x = ContainerStyle.arrowX();
		int y = ContainerStyle.arrowY();
		// La flèche s'éteint (version sombre par-dessus la dorée), puis la croix.
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, ARROW_OFF, x, y, 16, 13);
		int cx = x + 7;
		int cy = y + 5;
		for (int i = -3; i <= 3; i++) {
			graphics.fill(cx + i - 1, cy + i - 1, cx + i + 3, cy + i + 3, ERROR_DARK);
			graphics.fill(cx + i - 1, cy - i - 1, cx + i + 3, cy - i + 3, ERROR_DARK);
		}
		for (int i = -3; i <= 3; i++) {
			graphics.fill(cx + i, cy + i, cx + i + 2, cy + i + 2, ERROR_RED);
			graphics.fill(cx + i, cy - i, cx + i + 2, cy - i + 2, ERROR_RED);
		}
	}

	/**
	 * Fond du champ du nom de l'enclume (le texte est dessiné par Minecraft) : bac creusé, liseré
	 * doré quand on peut écrire, éteint sinon.
	 */
	public static void nameField(GuiGraphicsExtractor graphics, int x, int y, int width, int height, boolean enabled) {
		graphics.fill(x, y, x + width, y + height, 0xE00A0616);
		graphics.fill(x, y, x + width, y + 1, 0xFF04030A);
		graphics.fill(x, y, x + 1, y + height, 0xFF04030A);
		int rim = enabled ? ARGB.color(0.85f, 0xF3D68A) : ARGB.color(0.6f, 0x6E58B8);
		graphics.fill(x + 1, y + height - 1, x + width, y + height, rim);
		graphics.fill(x + width - 1, y + 1, x + width, y + height - 1, rim);
	}

	/** L'objet de la station sur un halo violet qui respire. */
	private static void stationIcon(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y) {
		float time = (Util.getMillis() % 600_000L) / 1000.0f;
		float pulse = 0.5f + 0.5f * Mth.sin(time * 1.6f);
		int size = 34 + Math.round(4 * pulse);
		graphics.blit(RenderPipelines.GUI_TEXTURED, GLOW, x + 8 - size / 2, y + 8 - size / 2, 0.0f, 0.0f,
			size, size, GLOW_TEXTURE, GLOW_TEXTURE, GLOW_TEXTURE, GLOW_TEXTURE, ARGB.color(0.5f + 0.2f * pulse, GLOW_COLOR));
		graphics.item(stack, x, y);
	}

	/** « + » doré de 8 x 8 (traits de 2 px) avec son ombre, centré sur (cx, cy). */
	private static void plus(GuiGraphicsExtractor graphics, int cx, int cy) {
		graphics.fill(cx - 3, cy, cx + 5, cy + 2, GOLD_DARK);
		graphics.fill(cx, cy - 3, cx + 2, cy + 5, GOLD_DARK);
		graphics.fill(cx - 4, cy - 1, cx + 4, cy + 1, GOLD);
		graphics.fill(cx - 1, cy - 4, cx + 1, cy + 4, GOLD);
	}
}
