package com.norako.fracturia.client.mixin.screen;

import com.norako.fracturia.client.screen.advancement.ui.AdvancementSprites;
import com.norako.fracturia.client.ui.StyledScreens;
import com.norako.fracturia.client.ui.UiSprites;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import net.minecraft.client.renderer.RenderPipelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Listes de Minecraft sur les écrans habillés par Fracturia ({@link StyledScreens}) : pas de fond
 * ni de traits de séparation (c'est le panneau de Fracturia qui sert de fond), une sélection à
 * bordure dorée, et des cartes derrière les mondes et les serveurs.
 */
@Mixin(AbstractSelectionList.class)
public abstract class SelectionListFrameMixin {
	@Inject(method = "extractListBackground", at = @At("HEAD"), cancellable = true)
	private void fracturia$skipListBackground(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		if (StyledScreens.ownsList((AbstractSelectionList<?>) (Object) this)) {
			ci.cancel();
		}
	}

	@Inject(method = "extractListSeparators", at = @At("HEAD"), cancellable = true)
	private void fracturia$skipListSeparators(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		if (StyledScreens.ownsList((AbstractSelectionList<?>) (Object) this)) {
			ci.cancel();
		}
	}

	/** Une carte derrière chaque monde ou serveur, éclairée au survol. */
	@Inject(method = "extractItem", at = @At("HEAD"))
	private void fracturia$worldCard(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, @Coerce LayoutElement entry, CallbackInfo ci) {
		AbstractSelectionList<?> list = (AbstractSelectionList<?>) (Object) this;
		if (isCard(entry) && StyledScreens.ownsList(list)) {
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, UiSprites.BUTTON, entry.getX(), entry.getY(), entry.getWidth(), entry.getHeight());
			if (((GuiEventListener) entry).isMouseOver(mouseX, mouseY) && list.isMouseOver(mouseX, mouseY)) {
				graphics.blitSprite(RenderPipelines.GUI_TEXTURED, UiSprites.BUTTON_HOVERED, entry.getX(), entry.getY(), entry.getWidth(), entry.getHeight(), 0.6f);
			}
		}
	}

	/** Les lignes qui ont une carte : mondes solo, serveurs enregistrés et parties en réseau local. */
	private static boolean isCard(Object entry) {
		return entry instanceof WorldSelectionList.WorldListEntry
			|| entry instanceof ServerSelectionList.OnlineServerEntry
			|| entry instanceof ServerSelectionList.NetworkServerEntry;
	}

	/** Sélection : bordure dorée de Fracturia au lieu du cadre blanc sur fond noir. */
	@Inject(method = "extractSelection", at = @At("HEAD"), cancellable = true)
	private void fracturia$goldSelection(GuiGraphicsExtractor graphics, @Coerce LayoutElement entry, int outlineColor, CallbackInfo ci) {
		if (StyledScreens.ownsList((AbstractSelectionList<?>) (Object) this)) {
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, AdvancementSprites.TAB_SELECTED, entry.getX(), entry.getY(), entry.getWidth(), entry.getHeight());
			ci.cancel();
		}
	}
}
