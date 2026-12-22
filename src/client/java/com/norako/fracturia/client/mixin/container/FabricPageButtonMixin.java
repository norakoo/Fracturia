package com.norako.fracturia.client.mixin.container;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.norako.fracturia.client.screen.creative.CreativeStyle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Boutons de page (◀ ▶) que Fabric ajoute au mode créatif quand il y a trop d'onglets : dessinés
 * au style Fracturia. Classe interne de Fabric : si elle change un jour, ce mixin est ignoré
 * ({@code require = 0}) et les boutons gardent simplement leur apparence d'origine.
 */
@Pseudo
@Mixin(targets = "net.fabricmc.fabric.impl.client.creativetab.FabricCreativeGuiComponents$CreativeModeTabButton")
public abstract class FabricPageButtonMixin {
	@Redirect(method = "extractContents", require = 0, at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIII)V"))
	private void fracturia$pageButton(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier texture, int x, int y, float u, float v,
		int width, int height, int textureWidth, int textureHeight) {
		// Dans la texture de Fabric : u = 10 pour « suivant », + 20 au survol ; v = 12 si désactivé.
		boolean next = (u % 20.0f) >= 10.0f;
		boolean hovered = u >= 20.0f;
		boolean active = v < 12.0f;
		CreativeStyle.extractPageButton(graphics, x, y, width, height, next, hovered, active);
	}
}
