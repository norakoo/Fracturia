package com.norako.fracturia.client.mixin;

import com.norako.fracturia.client.bossbar.BossBarStyles;
import com.norako.fracturia.client.bossbar.CustomBossBarRenderer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.resources.Identifier;
import net.minecraft.world.BossEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Remplace le dessin de la barre vanilla par celui de Fracturia quand le boss a un style personnalisé.
 * Le nom du boss au-dessus de la barre reste dessiné par Minecraft.
 */
@Mixin(BossHealthOverlay.class)
public abstract class BossHealthOverlayMixin {
	@Inject(
		method = "extractBar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IILnet/minecraft/world/BossEvent;)V",
		at = @At("HEAD"),
		cancellable = true
	)
	private void fracturia$extractCustomBar(GuiGraphicsExtractor graphics, int x, int y, BossEvent event, CallbackInfo ci) {
		Identifier style = BossBarStyles.get(event.getId());
		if (style != null) {
			CustomBossBarRenderer.extract(graphics, x, y, event.getProgress(), style);
			ci.cancel();
		}
	}
}
