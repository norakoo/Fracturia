package com.norako.fracturia.client.mixin.player;

import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.client.entity.player.PlayerRig;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.WingsLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Les élytres repliés suivent le dos du joueur. */
@Mixin(WingsLayer.class)
abstract class WingsLayerMixin {
	/** Accroupi, le jeu descend les ailes d'autant de pixels. */
	@Unique
	private static final float CROUCH = 3.0F;

	@Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/HumanoidRenderState;FF)V",
		at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", shift = At.Shift.AFTER))
	private void fracturia$followBack(PoseStack poseStack, SubmitNodeCollector collector, int light, HumanoidRenderState state, float yRot, float xRot, CallbackInfo info) {
		PlayerRig rig = state.getData(PlayerRig.KEY);
		if (rig != null) {
			rig.followChest(poseStack, state.isCrouching ? CROUCH : 0.0F);
		}
	}
}
