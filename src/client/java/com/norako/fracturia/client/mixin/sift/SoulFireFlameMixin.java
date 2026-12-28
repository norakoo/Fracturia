package com.norako.fracturia.client.mixin.sift;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.norako.fracturia.client.dimension.sift.soul.SoulFire;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.feature.FlameFeatureRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Donne aux flammes d'une créature malade les images du feu des âmes. */
@Mixin(FlameFeatureRenderer.class)
public abstract class SoulFireFlameMixin {
	@ModifyVariable(method = "prepare", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private TextureAtlasSprite fracturia$soulFire0(TextureAtlasSprite sprite, FlameFeatureRenderer.Submit submit, VertexConsumer buffer, TextureAtlasSprite fire0, TextureAtlasSprite fire1) {
		return fracturia$isSoulFire(submit) ? Minecraft.getInstance().getAtlasManager().get(SoulFire.SPRITE_0) : sprite;
	}

	@ModifyVariable(method = "prepare", at = @At("HEAD"), argsOnly = true, ordinal = 1)
	private TextureAtlasSprite fracturia$soulFire1(TextureAtlasSprite sprite, FlameFeatureRenderer.Submit submit, VertexConsumer buffer, TextureAtlasSprite fire0, TextureAtlasSprite fire1) {
		return fracturia$isSoulFire(submit) ? Minecraft.getInstance().getAtlasManager().get(SoulFire.SPRITE_1) : sprite;
	}

	@Unique
	private static boolean fracturia$isSoulFire(FlameFeatureRenderer.Submit submit) {
		return Boolean.TRUE.equals(submit.entityRenderState().getData(SoulFire.BURNING));
	}
}
