package com.norako.fracturia.client.mixin.hud;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.norako.fracturia.client.hud.ExperienceStyle;
import com.norako.fracturia.client.hud.HeldItemName;
import com.norako.fracturia.client.hud.HotbarStyle;
import com.norako.fracturia.client.hud.StatusIcons;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * HUD Fracturia, partie basse : fonds de la barre d'objets ({@link HotbarStyle}) et indicateur
 * d'attaque, chiffre du niveau d'expérience ({@link ExperienceStyle}) et nom de l'objet tenu
 * ({@link HeldItemName}).
 */
@Mixin(Hud.class)
public abstract class HudHotbarMixin {
	@Redirect(method = "extractItemHotbar", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
	private void fracturia$hotbarSprite(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite, int x, int y, int width, int height) {
		if (!HotbarStyle.blit(graphics, sprite, x, y, width, height)) {
			StatusIcons.blit(graphics, pipeline, sprite, x, y, width, height);
		}
	}

	/** Remplissage de l'indicateur d'attaque à côté de la barre. */
	@Redirect(method = "extractItemHotbar", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIIIIII)V"))
	private void fracturia$hotbarRegion(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite, int spriteWidth, int spriteHeight,
		int u, int v, int x, int y, int width, int height) {
		StatusIcons.blitRegion(graphics, pipeline, sprite, spriteWidth, spriteHeight, u, v, x, y, width, height);
	}

	@Redirect(method = "extractHotbarAndDecorations", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/contextualbar/ContextualBar;extractExperienceLevel(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;I)V"))
	private void fracturia$experienceLevel(GuiGraphicsExtractor graphics, Font font, int level) {
		ExperienceStyle.extractLevel(graphics, font, level);
	}

	@Redirect(method = "extractSelectedItemName", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;textWithBackdrop(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIII)V"))
	private void fracturia$heldItemName(GuiGraphicsExtractor graphics, Font font, Component name, int x, int y, int width, int color) {
		HeldItemName.extract(graphics, font, name, x, y, width, color);
	}
}
