package com.norako.fracturia.client.mixin.end;

import com.norako.fracturia.client.dimension.end.entity.enderman.EndermanShape;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.monster.enderman.EndermanModel;
import net.minecraft.client.renderer.entity.state.EndermanRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Remplace le corps et les mouvements de l'Enderman. */
@Mixin(EndermanModel.class)
abstract class EndermanModelMixin {
	@Unique
	private EndermanShape fracturia$shape;

	@Inject(method = "createBodyLayer", at = @At("HEAD"), cancellable = true)
	private static void fracturia$newBody(CallbackInfoReturnable<LayerDefinition> info) {
		info.setReturnValue(EndermanShape.create());
	}

	@Inject(method = "<init>", at = @At("TAIL"))
	private void fracturia$findParts(ModelPart root, CallbackInfo info) {
		fracturia$shape = new EndermanShape(root);
	}

	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/EndermanRenderState;)V", at = @At("HEAD"), cancellable = true)
	private void fracturia$newMotions(EndermanRenderState state, CallbackInfo info) {
		fracturia$shape.apply(state);
		info.cancel();
	}
}
