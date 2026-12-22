package com.norako.fracturia.client.mixin.hud;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.norako.fracturia.client.hud.StatusIcons;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * HUD Fracturia, jauges et icônes ({@link StatusIcons}) : cœurs, armure, faim, air, cœurs de
 * monture, fonds des effets actifs, viseur et indicateur d'attaque, plus la lueur rouge de vie
 * basse sous les cœurs.
 */
@Mixin(Hud.class)
public abstract class HudStatusMixin {
	private static final String BLIT_SPRITE =
		"Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V";
	private static final String BLIT_REGION =
		"Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIIIIII)V";

	@Redirect(method = {"extractHeart", "extractAirBubbles", "extractFood", "extractVehicleHealth", "extractEffects"},
		at = @At(value = "INVOKE", target = BLIT_SPRITE))
	private void fracturia$statusIcon(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite, int x, int y, int width, int height) {
		StatusIcons.blit(graphics, sprite, x, y, width, height);
	}

	/** {@code extractArmor} est statique : le détournement doit l'être aussi. */
	@Redirect(method = "extractArmor", at = @At(value = "INVOKE", target = BLIT_SPRITE))
	private static void fracturia$armorIcon(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite, int x, int y, int width, int height) {
		StatusIcons.blit(graphics, sprite, x, y, width, height);
	}

	/** Viseur et indicateur d'attaque sous le viseur. */
	@Redirect(method = "extractCrosshair", at = @At(value = "INVOKE", target = BLIT_SPRITE))
	private void fracturia$crosshair(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite, int x, int y, int width, int height) {
		StatusIcons.blit(graphics, pipeline, sprite, x, y, width, height);
	}

	@Redirect(method = "extractCrosshair", at = @At(value = "INVOKE", target = BLIT_REGION))
	private void fracturia$crosshairRegion(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite, int spriteWidth, int spriteHeight,
		int u, int v, int x, int y, int width, int height) {
		StatusIcons.blitRegion(graphics, pipeline, sprite, spriteWidth, spriteHeight, u, v, x, y, width, height);
	}

	@Inject(method = "extractHearts", at = @At("HEAD"))
	private void fracturia$dangerGlow(GuiGraphicsExtractor graphics, Player player, int xLeft, int yLineBase, int healthRowHeight,
		int heartOffsetIndex, float maxHealth, int currentHealth, int oldHealth, int absorption, boolean blink, CallbackInfo ci) {
		StatusIcons.dangerGlow(graphics, xLeft, yLineBase, maxHealth, currentHealth);
	}
}
