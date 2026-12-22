package com.norako.fracturia.client.screen.container;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;

/**
 * Couleurs d'un conteneur.
 *
 * @param accent couleur du liseré et du halo du bac (RGB)
 * @param moteAlt seconde couleur des éclats (RGB)
 * @param panelShade voile posé sur le panneau (ARGB, 0 = aucun)
 * @param motes vrai si des éclats flottent dans le bac
 */
public record ContainerTheme(int accent, int moteAlt, int panelShade, boolean motes) {
	/** Violet de Fracturia : coffres, tonneau, entonnoir, distributeur, établi. */
	public static final ContainerTheme DEFAULT = new ContainerTheme(0x6E58B8, 0xB79CFF, 0, false);
	/** Coffre de l'Ender : panneau assombri, bac vert d'End, éclats vert et violet. */
	public static final ContainerTheme ENDER = new ContainerTheme(0x2FB89A, 0xB07CFF, 0x7A02060A, true);
	/** Boîte de Shulker sans teinture (violet clair de la Shulker de base). */
	private static final int SHULKER_DEFAULT = 0x9A7BE8;

	private static @Nullable Screen cachedScreen;
	private static ContainerTheme cachedTheme = DEFAULT;

	/** Thème de l'écran ouvert (calculé une fois par écran). */
	public static ContainerTheme of(Screen screen) {
		if (screen != cachedScreen) {
			cachedScreen = screen;
			cachedTheme = compute(screen);
		}
		return cachedTheme;
	}

	private static ContainerTheme compute(Screen screen) {
		if (screen instanceof ShulkerBoxScreen) {
			int color = shulkerColor();
			return new ContainerTheme(color, 0xF3D68A, 0, false);
		}
		if (screen.getTitle().getContents() instanceof TranslatableContents contents
			&& "container.enderchest".equals(contents.getKey())) {
			return ENDER;
		}
		return DEFAULT;
	}

	/** Couleur de la boîte de Shulker visée par le joueur (celle qu'il vient d'ouvrir). */
	private static int shulkerColor() {
		Minecraft minecraft = Minecraft.getInstance();
		HitResult hit = minecraft.hitResult;
		if (minecraft.level != null && hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK
			&& minecraft.level.getBlockState(blockHit.getBlockPos()).getBlock() instanceof ShulkerBoxBlock shulker) {
			DyeColor dye = shulker.getColor();
			if (dye != null) {
				int rgb = dye.getTextureDiffuseColor() & 0xFFFFFF;
				// Les teintes très sombres (noir, gris) disparaîtraient sur le fond : on les éclaircit.
				int brightest = Math.max(rgb >> 16 & 0xFF, Math.max(rgb >> 8 & 0xFF, rgb & 0xFF));
				return brightest < 0x70 ? ARGB.srgbLerp(0.45f, rgb, 0x9A90B8) & 0xFFFFFF : rgb;
			}
		}
		return SHULKER_DEFAULT;
	}
}
