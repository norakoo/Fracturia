package com.norako.fracturia.client.mixin.player;

import com.norako.fracturia.client.entity.player.PlayerAnimator;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Le serveur ne dit pas qui a paré : le bruit du bouclier, si. */
@Mixin(ClientPacketListener.class)
abstract class ShieldBlockMixin {
	/** Distance entre le bruit et le joueur, en blocs. */
	@Unique
	private static final double FRACTURIA$REACH = 1.5;

	@Shadow
	private ClientLevel level;

	@Inject(method = "handleSoundEvent", at = @At("TAIL"))
	private void fracturia$feelBlow(ClientboundSoundPacket packet, CallbackInfo info) {
		if (!packet.getSound().is(SoundEvents.SHIELD_BLOCK.key())) {
			return;
		}
		Player player = level.getNearestPlayer(packet.getX(), packet.getY(), packet.getZ(), FRACTURIA$REACH, false);
		if (player != null && player.isBlocking()) {
			PlayerAnimator.block(player);
		}
	}
}
