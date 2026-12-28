package com.norako.fracturia.client.mixin.sift;

import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.client.dimension.sift.entity.humbler_burrower.BurrowerQuake;
import com.norako.fracturia.client.dimension.sift.entity.humbler_imago.ImagoQuake;
import com.norako.fracturia.client.dimension.sift.entity.monarch.MonarchQuake;
import com.norako.fracturia.client.dimension.sift.entity.warden.WardenQuake;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Ajoute la secousse des Wardens, des Humbler Burrowers, de l'Humbler Imago et du Monarch à celle des dégâts : le monde et la main bougent ensemble. */
@Mixin(GameRenderer.class)
abstract class WardenQuakeMixin {
	@Inject(method = "bobHurt", at = @At("HEAD"))
	private void fracturia$shake(CameraRenderState camera, PoseStack pose, CallbackInfo info) {
		WardenQuake.shake(pose, camera.cameraEntityPartialTicks);
		BurrowerQuake.shake(pose, camera.cameraEntityPartialTicks);
		ImagoQuake.shake(pose, camera.cameraEntityPartialTicks);
		MonarchQuake.shake(pose, camera.cameraEntityPartialTicks);
	}
}
