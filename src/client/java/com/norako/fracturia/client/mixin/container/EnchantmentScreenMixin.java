package com.norako.fracturia.client.mixin.container;

import com.norako.fracturia.client.screen.inventory.InventoryStyle;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Table d'enchantement : les mots en alphabet galactique passent du brun de Minecraft (illisible
 * sur nos boutons violets) au lilas, éteint quand l'enchantement est trop cher, doré au survol.
 */
@Mixin(EnchantmentScreen.class)
public abstract class EnchantmentScreenMixin {
	private static final int VANILLA_TEXT = 0xFF685E4A;
	private static final int VANILLA_TEXT_DISABLED = 0xFF342F25;
	private static final int VANILLA_TEXT_HOVERED = 0xFFFFFF80;

	@ModifyArg(method = "extractBackground", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;textWithWordWrap(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/FormattedText;IIIIZ)I"),
		index = 5)
	private int fracturia$runeColor(int color) {
		return switch (color) {
			case VANILLA_TEXT -> 0xFFB79CFF;
			case VANILLA_TEXT_DISABLED -> 0xFF5A4A80;
			case VANILLA_TEXT_HOVERED -> InventoryStyle.LABEL_COLOR;
			default -> color;
		};
	}
}
