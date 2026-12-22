package com.norako.fracturia.client.mixin.theme;

import com.norako.fracturia.client.ui.theme.UiThemes;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Applique le thème d'interface ({@link UiThemes}) à tout ce qui est dessiné : les sprites de
 * Fracturia sont remplacés par leur version du thème, et les couleurs de remplissage, de texte et
 * de teinte des images sont transformées. Hors d'un écran à thème, rien ne change.
 */
@Mixin(GuiGraphicsExtractor.class)
public abstract class ThemeGraphicsMixin {
	@Shadow
	@Final
	private TextureAtlas guiSprites;

	@ModifyArg(method = "blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIII)V",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/texture/TextureAtlas;getSprite(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;"))
	private Identifier fracturia$themeSprite(Identifier location) {
		return UiThemes.sprite(guiSprites, location);
	}

	@ModifyArg(method = "blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIIIIIII)V",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/texture/TextureAtlas;getSprite(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;"))
	private Identifier fracturia$themeSpriteRegion(Identifier location) {
		return UiThemes.sprite(guiSprites, location);
	}

	@ModifyVariable(method = "innerFill", at = @At("HEAD"), argsOnly = true, ordinal = 4)
	private int fracturia$themeFill(int color) {
		return UiThemes.color(color);
	}

	@ModifyVariable(method = "innerFill", at = @At("HEAD"), argsOnly = true)
	private @Nullable Integer fracturia$themeGradient(@Nullable Integer color) {
		return color == null ? null : UiThemes.color(color);
	}

	@ModifyVariable(method = "text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)V",
		at = @At("HEAD"), argsOnly = true, ordinal = 2)
	private int fracturia$themeText(int color) {
		return UiThemes.color(color);
	}

	@ModifyVariable(method = "innerBlit(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lcom/mojang/renderpearl/api/textures/GpuTextureView;Lcom/mojang/renderpearl/api/textures/GpuSampler;IIIIFFFFI)V",
		at = @At("HEAD"), argsOnly = true, ordinal = 4)
	private int fracturia$themeBlit(int color) {
		return UiThemes.color(color);
	}
}
