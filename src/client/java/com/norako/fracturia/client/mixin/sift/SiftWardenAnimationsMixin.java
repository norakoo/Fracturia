package com.norako.fracturia.client.mixin.sift;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.norako.fracturia.client.dimension.sift.entity.warden.SiftWardenAnimations;
import com.norako.fracturia.client.dimension.sift.entity.warden.WardenAnimator;
import com.norako.fracturia.client.dimension.sift.entity.warden.WardenAttackAnimations;
import com.norako.fracturia.client.dimension.sift.entity.warden.WardenLifeAnimations;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.monster.warden.WardenModel;
import net.minecraft.client.renderer.entity.state.WardenRenderState;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tous les Wardens jouent les animations de Fracturia à la place de celles du jeu. */
@Mixin(WardenModel.class)
abstract class SiftWardenAnimationsMixin {
	@Shadow
	@Final
	protected ModelPart head;

	@Unique
	private WardenAnimator fracturia$animator;

	@Inject(method = "<init>", at = @At("TAIL"))
	private void fracturia$createAnimator(ModelPart root, CallbackInfo info) {
		fracturia$animator = new WardenAnimator(root);
	}

	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/WardenRenderState;)V", at = @At("TAIL"))
	private void fracturia$animate(WardenRenderState state, CallbackInfo info) {
		fracturia$animator.animate(state, head);
	}

	@Inject(method = {"animateWalk", "animateIdlePose"}, at = @At("HEAD"), cancellable = true)
	private void fracturia$replaced(CallbackInfo info) {
		info.cancel();
	}

	@ModifyExpressionValue(method = "<init>",
		at = @At(value = "FIELD", opcode = Opcodes.GETSTATIC,
			target = "Lnet/minecraft/client/animation/definitions/WardenAnimation;WARDEN_EMERGE:Lnet/minecraft/client/animation/AnimationDefinition;"))
	private AnimationDefinition fracturia$emerge(AnimationDefinition vanilla) {
		return SiftWardenAnimations.EMERGE;
	}

	@ModifyExpressionValue(method = "<init>",
		at = @At(value = "FIELD", opcode = Opcodes.GETSTATIC,
			target = "Lnet/minecraft/client/animation/definitions/WardenAnimation;WARDEN_DIG:Lnet/minecraft/client/animation/AnimationDefinition;"))
	private AnimationDefinition fracturia$dig(AnimationDefinition vanilla) {
		return WardenLifeAnimations.DIG;
	}

	@ModifyExpressionValue(method = "<init>",
		at = @At(value = "FIELD", opcode = Opcodes.GETSTATIC,
			target = "Lnet/minecraft/client/animation/definitions/WardenAnimation;WARDEN_ROAR:Lnet/minecraft/client/animation/AnimationDefinition;"))
	private AnimationDefinition fracturia$roar(AnimationDefinition vanilla) {
		return WardenAttackAnimations.ROAR;
	}

	@ModifyExpressionValue(method = "<init>",
		at = @At(value = "FIELD", opcode = Opcodes.GETSTATIC,
			target = "Lnet/minecraft/client/animation/definitions/WardenAnimation;WARDEN_SNIFF:Lnet/minecraft/client/animation/AnimationDefinition;"))
	private AnimationDefinition fracturia$sniff(AnimationDefinition vanilla) {
		return WardenLifeAnimations.SNIFF;
	}
}
