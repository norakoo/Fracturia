package com.norako.fracturia.client.mixin.sift;

import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.client.dimension.sift.knockdown.KnockdownView;
import com.norako.fracturia.dimension.sift.knockdown.Knockdown;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Les mains d'un joueur projeté au sol sortent de l'écran jusqu'à ce qu'il se relève. */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
abstract class KnockdownHandsMixin {
	private static final float FAR_AWAY = 1.2F;

	@Inject(method = "submitHandsWithItems", at = @At("HEAD"))
	private void fracturia$dropHands(float partialTicks, PoseStack poseStack, SubmitNodeCollector collector, PlayerRenderState player, FirstPersonHandsAndItemsRenderState hands, CallbackInfo info) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player != null) {
			poseStack.translate(0.0F, -FAR_AWAY * KnockdownView.handsAway(Knockdown.ticks(minecraft.player, partialTicks)), 0.0F);
		}
	}
}
