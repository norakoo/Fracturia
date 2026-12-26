package com.norako.fracturia.client.mixin.player;

import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.client.entity.player.BendingPlayer;
import com.norako.fracturia.client.entity.player.PlayerLimbs;
import com.norako.fracturia.client.entity.player.PlayerRig;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Le corps du joueur, son armure et sa cape plient et suivent nos mouvements. */
@Mixin(PlayerModel.class)
abstract class PlayerModelMixin implements BendingPlayer {
	@Unique
	private PlayerLimbs fracturia$limbs;

	@Override
	public PlayerLimbs fracturia$limbs() {
		return fracturia$limbs;
	}

	@Inject(method = "<init>", at = @At("TAIL"))
	private void fracturia$cutLimbs(ModelPart root, boolean slim, CallbackInfo info) {
		fracturia$limbs = new PlayerLimbs((PlayerModel) (Object) this);
	}

	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
	private void fracturia$move(AvatarRenderState state, CallbackInfo info) {
		PlayerRig rig = state.getData(PlayerRig.KEY);
		if (rig == null) {
			fracturia$limbs.straighten();
		} else {
			fracturia$limbs.apply(rig, state.xRot, state.yRot);
		}
	}

	@Inject(method = "translateToHand(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lnet/minecraft/world/entity/HumanoidArm;Lcom/mojang/blaze3d/vertex/PoseStack;)V",
		at = @At("TAIL"))
	private void fracturia$followForearm(AvatarRenderState state, HumanoidArm arm, PoseStack poseStack, CallbackInfo info) {
		PlayerRig rig = state.getData(PlayerRig.KEY);
		fracturia$limbs.reachHand(arm, poseStack, rig == null ? null : rig.held(arm));
	}
}
