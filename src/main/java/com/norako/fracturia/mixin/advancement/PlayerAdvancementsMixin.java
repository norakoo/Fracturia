package com.norako.fracturia.mixin.advancement;

import com.norako.fracturia.advancement.AdvancementCounter;
import java.util.Map;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.advancements.AdvancementTree;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Juste après chaque envoi des avancements au joueur par Minecraft (connexion, déblocage,
 * progression, rechargement), on lui envoie aussi la progression réelle de chaque arbre.
 */
@Mixin(PlayerAdvancements.class)
public abstract class PlayerAdvancementsMixin {
	@Shadow
	private AdvancementTree tree;

	@Shadow
	@Final
	private Map<AdvancementHolder, AdvancementProgress> progress;

	@Inject(
		method = "flushDirty",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;send(Lnet/minecraft/network/protocol/Packet;)V",
			shift = At.Shift.AFTER
		)
	)
	private void fracturia$sendCounts(ServerPlayer player, boolean showAdvancements, CallbackInfo ci) {
		AdvancementCounter.send(player, tree, progress);
	}
}
