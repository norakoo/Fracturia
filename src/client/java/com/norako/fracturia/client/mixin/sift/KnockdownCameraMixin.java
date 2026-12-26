package com.norako.fracturia.client.mixin.sift;

import com.norako.fracturia.client.dimension.sift.knockdown.KnockdownView;
import com.norako.fracturia.dimension.sift.knockdown.Knockdown;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** La caméra d'un joueur projeté au sol tombe vraiment par terre, couchée sur le côté. */
@Mixin(Camera.class)
abstract class KnockdownCameraMixin {
	@Shadow
	private Entity entity;
	@Shadow
	private Vec3 position;
	@Shadow
	private float xRot;
	@Shadow
	private float yRot;
	@Shadow
	private boolean detached;
	@Shadow
	@Final
	private Quaternionf rotation;
	@Shadow
	@Final
	private Vector3f up;
	@Shadow
	@Final
	private Vector3f left;

	@Shadow
	protected abstract void setRotation(float yRot, float xRot);

	@Shadow
	protected abstract void setPosition(Vec3 position);

	@Inject(method = "alignWithEntity", at = @At("TAIL"))
	private void fracturia$fallDown(float partialTicks, CallbackInfo info) {
		if (detached || !(entity instanceof Player player)) {
			return;
		}
		float ticks = Knockdown.ticks(player, partialTicks);
		if (ticks == Knockdown.STANDING) {
			return;
		}
		KnockdownView.Head head = KnockdownView.head(ticks);
		double feet = Mth.lerp((double) partialTicks, player.yo, player.getY());
		setPosition(new Vec3(position.x, feet + head.eyeHeight((float) (position.y - feet)), position.z));
		setRotation(yRot, head.pitch(xRot));
		// Suit l'option « Effets de distorsion » : à 0 %, la caméra descend au sol sans se pencher
		float roll = head.roll() * Minecraft.getInstance().options.screenEffectScale().get().floatValue();
		rotation.rotateZ(roll * Mth.DEG_TO_RAD);
		new Vector3f(0.0F, 1.0F, 0.0F).rotate(rotation, up);
		new Vector3f(-1.0F, 0.0F, 0.0F).rotate(rotation, left);
	}
}
