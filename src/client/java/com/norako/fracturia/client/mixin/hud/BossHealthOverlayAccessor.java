package com.norako.fracturia.client.mixin.hud;

import java.util.Map;
import java.util.UUID;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.world.BossEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Donne accès aux barres de boss affichées et au dessin d'une barre vanilla.
 */
@Mixin(BossHealthOverlay.class)
public interface BossHealthOverlayAccessor {
	@Accessor("events")
	Map<UUID, LerpingBossEvent> fracturia$getEvents();

	@Invoker("extractBar")
	void fracturia$extractVanillaBar(GuiGraphicsExtractor graphics, int x, int y, BossEvent event);
}
