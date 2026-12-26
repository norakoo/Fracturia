package com.norako.fracturia.client.mixin.end;

import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.client.dimension.end.entity.enderman.EndermanAnimator;
import com.norako.fracturia.client.dimension.end.entity.enderman.EndermanEffects;
import net.minecraft.client.model.monster.enderman.EndermanModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EndermanRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.EndermanRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Transmet au modèle le mouvement de l'Enderman, et dessine ses yeux et ses silhouettes. */
@Mixin(EndermanRenderer.class)
abstract class EndermanRendererMixin extends MobRenderer<Enderman, EndermanRenderState, EndermanModel<EndermanRenderState>> {
	private EndermanRendererMixin(EntityRendererProvider.Context context, EndermanModel<EndermanRenderState> model, float shadow) {
		super(context, model, shadow);
	}

	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/monster/Enderman;Lnet/minecraft/client/renderer/entity/state/EndermanRenderState;F)V",
		at = @At("TAIL"))
	private void fracturia$extractMotion(Enderman enderman, EndermanRenderState state, float partialTicks, CallbackInfo info) {
		EndermanAnimator.extract(enderman, state, partialTicks);
	}

	@Override
	public void submit(EndermanRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		super.submit(state, poseStack, collector, camera);
		if (state.deathTime <= 0.0F) {
			EndermanEffects.submit(state, poseStack, collector);
		}
	}

	@Override
	protected AABB getBoundingBoxForCulling(Enderman enderman, float partialTicks) {
		return EndermanAnimator.cullingBox(enderman, super.getBoundingBoxForCulling(enderman, partialTicks));
	}
}
