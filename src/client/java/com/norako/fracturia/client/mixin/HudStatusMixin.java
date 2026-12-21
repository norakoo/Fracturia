package com.norako.fracturia.client.mixin;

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
 * HUD Fracturia, jauges du joueur : cœurs, armure, faim et air ({@link StatusIcons}), plus la
 * lueur rouge de vie basse sous les cœurs.
 */
@Mixin(Hud.class)
public abstract class HudStatusMixin {
	private static final String BLIT_SPRITE =
		"Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V";

	@Redirect(method = {"extractHeart", "extractAirBubbles", "extractFood"}, at = @At(value = "INVOKE", target = BLIT_SPRITE))
	private void fracturia$statusIcon(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite, int x, int y, int width, int height) {
		StatusIcons.blit(graphics, sprite, x, y, width, height);
	}

	/** {@code extractArmor} est statique : le détournement doit l'être aussi. */
	@Redirect(method = "extractArmor", at = @At(value = "INVOKE", target = BLIT_SPRITE))
	private static void fracturia$armorIcon(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite, int x, int y, int width, int height) {
		StatusIcons.blit(graphics, sprite, x, y, width, height);
	}

	@Inject(method = "extractHearts", at = @At("HEAD"))
	private void fracturia$dangerGlow(GuiGraphicsExtractor graphics, Player player, int xLeft, int yLineBase, int healthRowHeight,
		int heartOffsetIndex, float maxHealth, int currentHealth, int oldHealth, int absorption, boolean blink, CallbackInfo ci) {
		StatusIcons.dangerGlow(graphics, xLeft, yLineBase, maxHealth, currentHealth);
	}
}
