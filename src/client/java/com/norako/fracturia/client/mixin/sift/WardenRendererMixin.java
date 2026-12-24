package com.norako.fracturia.client.mixin.sift;

import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.client.dimension.sift.effect.WardenEffects;
import com.norako.fracturia.client.dimension.sift.entity.WardenMotion;
import com.norako.fracturia.dimension.sift.entity.WardenAction;
import net.minecraft.client.model.monster.warden.WardenModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.WardenRenderer;
import net.minecraft.client.renderer.entity.state.WardenRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Transmet au modèle le mouvement en cours du Warden, et dessine les effets de ses attaques. */
@Mixin(WardenRenderer.class)
abstract class WardenRendererMixin extends MobRenderer<Warden, WardenRenderState, WardenModel> {
	/** Les effets débordent du Warden : ils restent visibles même s'il sort de l'écran. */
	@Unique
	private static final double FRACTURIA$EFFECT_RANGE = 8.0;

	private WardenRendererMixin(EntityRendererProvider.Context context, WardenModel model, float shadow) {
		super(context, model, shadow);
	}

	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/monster/warden/Warden;Lnet/minecraft/client/renderer/entity/state/WardenRenderState;F)V",
		at = @At("TAIL"))
	private void fracturia$extractMotion(Warden warden, WardenRenderState state, float partialTicks, CallbackInfo info) {
		WardenMotion.extract(warden, state, partialTicks);
		WardenEffects.extract(warden, state);
	}

	@Override
	public void submit(WardenRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		super.submit(state, pose, collector, camera);
		WardenEffects.submit(state, pose, collector, camera);
	}

	@Override
	protected AABB getBoundingBoxForCulling(Warden warden, float partialTicks) {
		AABB box = super.getBoundingBoxForCulling(warden, partialTicks);
		return WardenAction.of(warden) == null ? box : box.inflate(FRACTURIA$EFFECT_RANGE);
	}
}
