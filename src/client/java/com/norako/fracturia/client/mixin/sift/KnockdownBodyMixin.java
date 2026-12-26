package com.norako.fracturia.client.mixin.sift;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.norako.fracturia.client.dimension.sift.knockdown.KnockdownView;
import com.norako.fracturia.dimension.sift.knockdown.Knockdown;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Vu de l'extérieur, un joueur projeté au sol bascule sur le dos, puis se relève. */
@Mixin(AvatarRenderer.class)
abstract class KnockdownBodyMixin {
	@Unique
	private static final RenderStateDataKey<Float> LYING = RenderStateDataKey.create(() -> "fracturia:knocked_down");
	/** Couché, son dos est à cette hauteur du sol, en blocs. */
	@Unique
	private static final float BACK = 0.14F;

	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
	private void fracturia$extractLying(Avatar avatar, AvatarRenderState state, float partialTicks, CallbackInfo info) {
		state.setData(LYING, avatar instanceof Player player ? KnockdownView.lying(Knockdown.ticks(player, partialTicks)) : 0.0F);
	}

	@Inject(method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V", at = @At("TAIL"))
	private void fracturia$lieDown(AvatarRenderState state, PoseStack poseStack, float bodyRot, float entityScale, CallbackInfo info) {
		float lying = state.getDataOrDefault(LYING, 0.0F);
		if (lying > 0.0F) {
			poseStack.translate(0.0F, BACK * lying, 0.0F);
			poseStack.rotateDegrees(Axis.XP, 90.0F * lying);
		}
	}
}
