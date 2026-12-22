package com.norako.fracturia.client.mixin.widget;

import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Transparence d'un widget (fondu des écrans), pour l'habillage Fracturia. */
@Mixin(AbstractWidget.class)
public interface AbstractWidgetAccessor {
	@Accessor("alpha")
	float fracturia$getAlpha();
}
