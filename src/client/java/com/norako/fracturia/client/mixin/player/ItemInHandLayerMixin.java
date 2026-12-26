package com.norako.fracturia.client.mixin.player;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.client.entity.player.PlayerRig;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Pendant nos gestes, le jeu ne fait pas bouger en plus l'objet dans la main. */
@Mixin(ItemInHandLayer.class)
abstract class ItemInHandLayerMixin {
	@Unique
	private static boolean fracturia$isOurs(ArmedEntityRenderState state, HumanoidArm arm) {
		PlayerRig rig = state.getData(PlayerRig.KEY);
		return rig != null && rig.held(arm) != null;
	}

	@WrapOperation(method = "submitArmWithItem", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/model/effects/SpearAnimations;thirdPersonAttackItem(Lnet/minecraft/client/renderer/entity/state/ArmedEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;)V"))
	private void fracturia$holdSpear(ArmedEntityRenderState state, PoseStack poseStack, Operation<Void> original, @Local(argsOnly = true) HumanoidArm arm) {
		if (!fracturia$isOurs(state, arm)) {
			original.call(state, poseStack);
		}
	}

	@WrapOperation(method = "submitArmWithItem", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/model/HumanoidModel$ArmPose;animateUseItem(Lnet/minecraft/client/renderer/entity/state/ArmedEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FLnet/minecraft/world/entity/HumanoidArm;Lnet/minecraft/world/item/ItemStack;)V"))
	private void fracturia$holdItem(HumanoidModel.ArmPose pose, ArmedEntityRenderState state, PoseStack poseStack, float ticks, HumanoidArm arm, ItemStack item,
		Operation<Void> original) {
		if (!fracturia$isOurs(state, arm)) {
			original.call(pose, state, poseStack, ticks, arm, item);
		}
	}
}
