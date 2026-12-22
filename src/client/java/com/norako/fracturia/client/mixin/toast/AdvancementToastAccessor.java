package com.norako.fracturia.client.mixin.toast;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lit le progrès porté par une notification de progrès. */
@Mixin(AdvancementToast.class)
public interface AdvancementToastAccessor {
	@Accessor("advancement")
	AdvancementHolder fracturia$advancement();
}
