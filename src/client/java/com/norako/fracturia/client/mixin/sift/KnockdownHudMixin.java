package com.norako.fracturia.client.mixin.sift;

import com.norako.fracturia.client.dimension.sift.knockdown.KnockdownHud;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** L'interface d'un joueur assommé est mise à part à partir du viseur. Ses paupières, dessinées avant, restent nettes. */
@Mixin(Hud.class)
abstract class KnockdownHudMixin {
	@Shadow
	@Final
	private Minecraft minecraft;

	@Inject(method = "extractRenderState", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/Hud;extractCrosshair(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V"))
	private void fracturia$beginDazed(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo info) {
		KnockdownHud.begin(graphics, deltaTracker.getGameTimeDeltaPartialTick(false));
	}

	/** Un menu ouvert reste net : l'interface s'arrête avant lui. Sinon, elle va jusqu'aux notifications, voir KnockdownGuiMixin. */
	@Inject(method = "extractRenderState", at = @At("RETURN"))
	private void fracturia$endBeforeScreen(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo info) {
		if (minecraft.gui.screen() != null) {
			KnockdownHud.end(graphics, deltaTracker.getGameTimeDeltaPartialTick(false));
		}
	}
}
