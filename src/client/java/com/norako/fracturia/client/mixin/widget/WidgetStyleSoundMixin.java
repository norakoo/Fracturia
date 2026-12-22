package com.norako.fracturia.client.mixin.widget;

import com.norako.fracturia.client.ui.UiSounds;
import com.norako.fracturia.client.ui.widget.WidgetStyle;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.sounds.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Le clic des widgets de Minecraft devient le petit clic de Fracturia, là où ils ont son style. */
@Mixin(AbstractWidget.class)
public abstract class WidgetStyleSoundMixin {
	@Inject(method = "playDownSound", at = @At("HEAD"), cancellable = true)
	private void fracturia$styledClick(SoundManager soundManager, CallbackInfo ci) {
		if (WidgetStyle.enabled()) {
			UiSounds.play(UiSounds.BUTTON);
			ci.cancel();
		}
	}
}
