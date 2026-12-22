package com.norako.fracturia.client.mixin.screen;

import com.norako.fracturia.client.screen.options.OptionsFrame;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Met les écrans du menu Options dans le cadre de Fracturia ({@link OptionsFrame}) : après chaque
 * mise en page (ouverture, redimensionnement, reconstruction), et à la place du décor de Minecraft.
 * Les autres écrans ne sont pas touchés.
 */
@Mixin(Screen.class)
public abstract class ScreenOptionsFrameMixin {
	@Shadow
	protected abstract <T extends GuiEventListener & Renderable & NarratableEntry> T addRenderableWidget(T widget);

	@Shadow
	protected abstract void removeWidget(GuiEventListener widget);

	@Shadow
	protected abstract void extractBlurredBackground(GuiGraphicsExtractor graphics);

	@Inject(method = "init(II)V", at = @At("TAIL"))
	private void fracturia$frameAfterInit(int width, int height, CallbackInfo ci) {
		fracturia$arrange();
	}

	@Inject(method = "resize", at = @At("TAIL"))
	private void fracturia$frameAfterResize(int width, int height, CallbackInfo ci) {
		fracturia$arrange();
	}

	@Inject(method = "rebuildWidgets", at = @At("TAIL"))
	private void fracturia$frameAfterRebuild(CallbackInfo ci) {
		fracturia$arrange();
	}

	@Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
	private void fracturia$frameBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo ci) {
		Screen self = (Screen) (Object) this;
		if (OptionsFrame.isFramed(self)) {
			OptionsFrame.extractBackground(self, graphics, () -> extractBlurredBackground(graphics));
			net.minecraft.client.Minecraft.getInstance().gui.hud.extractDeferredSubtitles();
			ci.cancel();
		}
	}

	private void fracturia$arrange() {
		OptionsFrame.arrange((Screen) (Object) this, widget -> addRenderableWidget(widget), this::removeWidget);
	}
}
