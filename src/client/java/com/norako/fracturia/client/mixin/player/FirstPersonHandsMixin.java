package com.norako.fracturia.client.mixin.player;

import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.client.dimension.sift.item.SiftiteSense;
import com.norako.fracturia.client.entity.player.FirstPersonHands;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** À la première personne, ses mains bougent avec lui et font nos gestes. */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
abstract class FirstPersonHandsMixin {
	@Unique
	private static HumanoidArm fracturia$arm(AvatarRenderState avatar, InteractionHand hand) {
		return hand == InteractionHand.MAIN_HAND ? avatar.mainArm : avatar.mainArm.getOpposite();
	}

	@Inject(method = "submitArmWithItem", cancellable = true,
		at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", ordinal = 0, shift = At.Shift.AFTER))
	private void fracturia$move(PlayerRenderState player, FirstPersonHandsAndItemsRenderState state, float partialTicks, float xRot, InteractionHand hand, float attack,
		ItemStack item, float lowered, PoseStack poseStack, SubmitNodeCollector collector, int light, CallbackInfo info) {
		SiftiteSense.shake(poseStack, item, partialTicks);
		AvatarRenderState avatar = player.avatarRenderState;
		FirstPersonHands hands = avatar == null ? null : avatar.getData(FirstPersonHands.KEY);
		if (hands == null) {
			return;
		}
		boolean main = hand == InteractionHand.MAIN_HAND;
		HumanoidArm arm = fracturia$arm(avatar, hand);
		hands.sway(poseStack, hand, arm, item);
		if (item.has(DataComponents.MAP_ID)) {
			return;
		}
		if (item.getItem() instanceof ShieldItem && avatar.isUsingItem && avatar.useItemHand == hand) {
			hands.shield(poseStack, arm);
			return;
		}
		ItemStack other = main ? state.offHandItem : state.mainHandItem;
		if (hands.submit(avatar, arm, item, other.isEmpty(), main ? state.mainHandRenderState : state.offHandRenderState, poseStack, collector, light)) {
			poseStack.popPose();
			info.cancel();
		}
	}

	/** L'objet sort et se range à notre façon : le jeu ne le baisse plus. */
	@ModifyVariable(method = "submitArmWithItem", at = @At("HEAD"), argsOnly = true, ordinal = 3)
	private float fracturia$raise(float lowered, PlayerRenderState player) {
		return player.avatarRenderState == null || player.avatarRenderState.getData(FirstPersonHands.KEY) == null ? lowered : 0.0F;
	}
}
