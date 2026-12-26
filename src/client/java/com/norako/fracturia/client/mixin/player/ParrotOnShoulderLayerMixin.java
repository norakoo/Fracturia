package com.norako.fracturia.client.mixin.player;

import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.client.entity.player.PlayerRig;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ParrotOnShoulderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.animal.parrot.Parrot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Le perroquet reste posé sur l'épaule du joueur. */
@Mixin(ParrotOnShoulderLayer.class)
abstract class ParrotOnShoulderLayerMixin {
	/** Accroupi, le jeu descend le perroquet d'autant de pixels. */
	@Unique
	private static final float CROUCH = 3.2F;

	@Inject(method = "submitOnShoulder", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", shift = At.Shift.AFTER))
	private void fracturia$followShoulder(PoseStack poseStack, SubmitNodeCollector collector, int light, AvatarRenderState state, Parrot.Variant variant, float yRot,
		float xRot, boolean left, CallbackInfo info) {
		PlayerRig rig = state.getData(PlayerRig.KEY);
		if (rig != null) {
			rig.followChest(poseStack, state.isCrouching ? CROUCH : 0.0F);
		}
	}
}
