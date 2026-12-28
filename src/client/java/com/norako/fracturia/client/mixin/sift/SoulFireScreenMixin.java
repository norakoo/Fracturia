package com.norako.fracturia.client.mixin.sift;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.norako.fracturia.client.dimension.sift.soul.SoulFire;
import com.norako.fracturia.dimension.sift.soul.Soulsickness;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.resources.model.sprite.SpriteId;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Le joueur qui a la Soulsickness voit des flammes bleues au bas de son écran. */
@Mixin(ScreenEffectRenderer.class)
public abstract class SoulFireScreenMixin {
	@ModifyExpressionValue(method = "submit", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/state/level/PlayerRenderState;isOnFire:Z"))
	private boolean fracturia$burns(boolean onFire) {
		return onFire || fracturia$isSick();
	}

	@ModifyExpressionValue(method = "submit", at = @At(value = "FIELD", target = "Lnet/minecraft/client/resources/model/ModelBakery;FIRE_1:Lnet/minecraft/client/resources/model/sprite/SpriteId;"))
	private SpriteId fracturia$soulFire(SpriteId fire) {
		return fracturia$isSick() ? SoulFire.SPRITE_1 : fire;
	}

	@Unique
	private static boolean fracturia$isSick() {
		Minecraft minecraft = Minecraft.getInstance();
		return minecraft.player != null && Soulsickness.isBurning(minecraft.player);
	}
}
