package com.norako.fracturia.client.mixin.hud;

import com.norako.fracturia.client.hud.ExperienceStyle;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.contextualbar.ContextualBar;
import net.minecraft.client.gui.contextualbar.ExperienceBar;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Barre d'expérience Fracturia ({@link ExperienceStyle}) à la place des sprites verts. */
@Mixin(ExperienceBar.class)
public abstract class ExperienceBarMixin implements ContextualBar {
	@Shadow
	@Final
	private Minecraft minecraft;

	@Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
	private void fracturia$experienceBar(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
		ExperienceStyle.extractBar(graphics, minecraft.player, left(minecraft.getWindow()), top(minecraft.getWindow()));
		ci.cancel();
	}
}
