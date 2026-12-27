package com.norako.fracturia.client.mixin.player;

import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.client.entity.player.BendingPlayer;
import com.norako.fracturia.client.entity.player.PlayerAnimator;
import com.norako.fracturia.client.entity.player.PlayerRig;
import com.norako.fracturia.client.entity.player.SwingTrail;
import com.norako.fracturia.client.entity.player.SwingTrailLayer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Transmet au modèle le mouvement du joueur. */
@Mixin(AvatarRenderer.class)
abstract class AvatarRendererMixin extends LivingEntityRenderer<Avatar, AvatarRenderState, PlayerModel> {
	private AvatarRendererMixin(EntityRendererProvider.Context context, PlayerModel model, float shadow) {
		super(context, model, shadow);
	}

	@Inject(method = "<init>", at = @At("TAIL"))
	private void fracturia$addTrail(EntityRendererProvider.Context context, boolean slim, CallbackInfo info) {
		addLayer(new SwingTrailLayer(this));
	}

	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
	private void fracturia$extractMotion(Avatar avatar, AvatarRenderState state, float partialTicks, CallbackInfo info) {
		if (avatar instanceof Player player) {
			PlayerAnimator.extract(player, state, partialTicks);
		} else {
			state.setData(PlayerRig.KEY, null);
			state.setData(SwingTrail.KEY, null);
		}
	}

	/** À la première personne, le bras reste droit. */
	@Inject(method = "renderHand", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitModelPart(Lnet/minecraft/client/model/geom/ModelPart;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;IILnet/minecraft/client/renderer/texture/UvMapping;)V"))
	private void fracturia$straightenArm(PoseStack poseStack, SubmitNodeCollector collector, int light, Identifier skin, ModelPart arm, boolean sleeve, CallbackInfo info) {
		((BendingPlayer) getModel()).fracturia$limbs().straighten();
	}
}
