package com.norako.fracturia.client.mixin.screen;

import com.norako.fracturia.client.dimension.sift.hud.SiftVeins;
import com.norako.fracturia.client.screen.loading.LoadingStyle;
import com.norako.fracturia.client.ui.StyledScreens;
import com.norako.fracturia.client.ui.background.MenuSky;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Chargement du monde aux couleurs de Fracturia ({@link LoadingStyle}) à la place de la carte des
 * chunks et de la barre verte. Pendant un voyage par portail, le décor du portail est gardé
 * (le Sculk pour le Sift).
 */
@Mixin(LevelLoadingScreen.class)
public abstract class LevelLoadingScreenMixin extends Screen {
	@Shadow
	@Final
	private static Component DOWNLOADING_TERRAIN_TEXT;
	@Shadow
	private LevelLoadTracker loadTracker;
	@Shadow
	private float smoothedProgress;
	@Shadow
	private long lastNarration;
	@Shadow
	private LevelLoadingScreen.Reason reason;

	protected LevelLoadingScreenMixin(Component title) {
		super(title);
	}

	@Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
	private void fracturia$styledLoading(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo ci) {
		if (!StyledScreens.isShowing()) {
			return;
		}
		super.extractRenderState(graphics, mouseX, mouseY, a);
		long now = Util.getMillis();
		if (now - lastNarration > 2000L) {
			lastNarration = now;
			triggerImmediateNarration(true);
		}
		float progress = loadTracker.hasProgress() ? smoothedProgress : -1.0f;
		LoadingStyle.extract(graphics, font, width, height, DOWNLOADING_TERRAIN_TEXT, progress,
			reason == LevelLoadingScreen.Reason.OTHER && !SiftVeins.isCrossing());
		ci.cancel();
	}

	@Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
	private void fracturia$styledBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo ci) {
		if (SiftVeins.isCrossing()) {
			graphics.fill(0, 0, width, height, 0xFF000000);
			SiftVeins.extract(graphics, a);
			ci.cancel();
		} else if (reason == LevelLoadingScreen.Reason.OTHER && StyledScreens.isShowing()) {
			MenuSky.extract(graphics, width, height, () -> extractBlurredBackground(graphics));
			ci.cancel();
		}
	}
}
