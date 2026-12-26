package com.norako.fracturia.client.mixin.sift;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.norako.fracturia.client.dimension.sift.knockdown.KnockdownHud;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.function.Supplier;

/** Dessine l'interface d'un joueur assommé dans l'image à part de KnockdownHud, au lieu de l'écran. */
@Mixin(GuiRenderer.class)
abstract class KnockdownGuiRendererMixin {
	@Unique
	private static final int NONE = -1;

	/** De type GuiRenderer.Draw, qui est privé. */
	@Shadow
	@Final
	private List<?> draws;
	@Shadow
	private @Nullable RenderPipeline previousPipeline;
	/** Où commence et où finit l'interface parmi les dessins. */
	@Unique
	private int fracturia$hudStart = NONE;
	@Unique
	private int fracturia$hudEnd = NONE;

	@Inject(method = "prepare", at = @At("HEAD"))
	private void fracturia$forgetHud(CallbackInfo info) {
		fracturia$hudStart = NONE;
		fracturia$hudEnd = NONE;
	}

	@Inject(method = "addElementToMesh", at = @At("HEAD"), cancellable = true)
	private void fracturia$findHud(GuiElementRenderState element, CallbackInfo info) {
		if (KnockdownHud.isStart(element)) {
			fracturia$hudStart = draws.size();
			// Le prochain élément ouvre un nouveau dessin : sinon, il pourrait rejoindre celui d'avant l'interface
			previousPipeline = null;
			info.cancel();
		} else if (KnockdownHud.isEnd(element)) {
			fracturia$hudEnd = draws.size();
		}
	}

	@WrapMethod(method = "executeDrawRange")
	private void fracturia$drawHudApart(Supplier<String> label, RenderTarget screen, GpuBufferSlice transforms, int start, int end, Operation<Void> original) {
		RenderTarget hud = KnockdownHud.target();
		if (hud == null || fracturia$hudStart < start || fracturia$hudEnd < fracturia$hudStart || fracturia$hudEnd >= end) {
			original.call(label, screen, transforms, start, end);
			return;
		}
		original.call(label, screen, transforms, start, fracturia$hudStart);
		RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(hud.getColorTexture(), GuiRenderer.CLEAR_COLOR, hud.getDepthTexture(), 0.0);
		original.call(label, hud, transforms, fracturia$hudStart, fracturia$hudEnd);
		original.call(label, screen, transforms, fracturia$hudEnd, end);
	}
}
