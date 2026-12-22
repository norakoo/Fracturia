package com.norako.fracturia.client.mixin.widget;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.norako.fracturia.client.ui.widget.WidgetStyle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Cadre des champs de texte de Minecraft au style Fracturia, sur les écrans où {@link WidgetStyle#enabled()} est vrai. */
@Mixin(EditBox.class)
public abstract class WidgetStyleFieldMixin {
	@Redirect(method = "extractWidgetRenderState", at = @At(value = "INVOKE", ordinal = 0,
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
	private void fracturia$styledField(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite, int x, int y, int width, int height) {
		if (!WidgetStyle.enabled()) {
			graphics.blitSprite(pipeline, sprite, x, y, width, height);
			return;
		}
		EditBox self = (EditBox) (Object) this;
		WidgetStyle.field(graphics, x, y, width, height, self.isFocused(), self.isActive());
	}
}
