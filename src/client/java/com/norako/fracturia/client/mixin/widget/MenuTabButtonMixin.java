package com.norako.fracturia.client.mixin.widget;

import com.norako.fracturia.client.ui.StyledScreens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.TabButton;
import net.minecraft.client.gui.components.tabs.MenuTabBar;
import net.minecraft.util.ARGB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Onglets de Minecraft (création de monde...) au style des onglets du Firmament : un simple texte,
 * doré et souligné quand l'onglet est ouvert, éclairci et souligné de violet au survol.
 */
@Mixin(MenuTabBar.MenuTabButton.class)
public abstract class MenuTabButtonMixin {
	private static final int TEXT_COLOR = 0xFF9C95BA;
	private static final int TEXT_COLOR_HOVERED = 0xFFE6E1F5;
	private static final int TEXT_COLOR_SELECTED = 0xFFF3D68A;
	private static final int TEXT_COLOR_INACTIVE = 0xFF5C5670;
	private static final int LINE_COLOR = 0xFFC9A24A;
	private static final int LINE_HOVER_COLOR = 0xB39C7BEA;

	@Inject(method = "extractWidgetRenderState", at = @At("HEAD"), cancellable = true)
	private void fracturia$styledTab(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo ci) {
		if (!StyledScreens.isShowing()) {
			return;
		}
		TabButton self = (TabButton) (Object) this;
		Font font = Minecraft.getInstance().font;
		boolean selected = self.isSelected();
		boolean hovered = self.isHoveredOrFocused() && !selected && self.active;
		int color = !self.active ? TEXT_COLOR_INACTIVE : selected ? TEXT_COLOR_SELECTED : hovered ? TEXT_COLOR_HOVERED : TEXT_COLOR;
		int center = self.getX() + self.getWidth() / 2;
		graphics.centeredText(font, self.getMessage(), center, self.getY() + (self.getHeight() - font.lineHeight) / 2, color);
		int lineY = self.getBottom() - 3;
		if (selected) {
			int half = Math.min(font.width(self.getMessage()) / 2 + 6, self.getWidth() / 2 - 2);
			graphics.fill(center - half, lineY, center + half, lineY + 1, LINE_COLOR);
		} else if (hovered) {
			int half = self.getWidth() / 4;
			graphics.fill(center - half, lineY, center + half, lineY + 1, LINE_HOVER_COLOR);
		}
		ci.cancel();
	}
}
