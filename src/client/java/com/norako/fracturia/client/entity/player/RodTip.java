package com.norako.fracturia.client.entity.player;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.FishingHookRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** Le bout de la canne à pêche, là où elle est dessinée : la ligne part de là, quel que soit le geste. */
public final class RodTip {
	/** Depuis la place de l'objet, en blocs : dans ses propres mains, puis dans celles qu'on voit de l'extérieur. */
	private static final Vector3d IN_VIEW = new Vector3d(0, 0.48, -0.09);
	private static final Vector3f IN_HAND = new Vector3f(0, 0.75F, 0.24F);
	private static final double LAG = 0.1;
	/** Le champ de vision avec lequel le jeu dessine ses mains, en degrés. */
	private static final double HANDS_FOV = 70;
	/** Plus loin du joueur, ce n'est pas lui dans le monde, mais son portrait dans l'inventaire. */
	private static final double FARTHEST = 4;

	/** Depuis les pieds de chaque joueur. */
	private static final Map<Player, Vec3> HELD = new WeakHashMap<>();

	private RodTip() {
	}

	/** Un joueur tient sa canne, vu de l'extérieur. @param feet où il est */
	public static void held(int player, Vec3 feet, PoseStack poseStack) {
		Minecraft minecraft = Minecraft.getInstance();
		Entity entity = minecraft.level == null ? null : minecraft.level.getEntity(player);
		if (entity instanceof Player holder) {
			Vector3f tip = poseStack.last().pose().transformPosition(new Vector3f(IN_HAND));
			Vec3 offset = minecraft.gameRenderer.mainCamera().position().add(tip.x, tip.y, tip.z).subtract(feet);
			if (offset.lengthSqr() < FARTHEST * FARTHEST) {
				HELD.put(holder, offset);
			}
		}
	}

	/** Où attacher sa ligne, ou null si sa canne n'a pas encore été dessinée. */
	public static @Nullable Vec3 of(Player owner, float partialTicks) {
		Minecraft minecraft = Minecraft.getInstance();
		if (owner instanceof LocalPlayer self && minecraft.options.getCameraType().isFirstPerson()) {
			Vector3d tip = PlayerAnimator.seen(self, partialTicks).seen(ViewShape.ROD, FishingHookRenderer.getHoldingArm(self), new Vector3d(IN_VIEW));
			// Ses mains suivent la caméra avec un léger retard, comme dans le jeu.
			double lagX = LAG * (self.getViewXRot(partialTicks) - Mth.lerp(partialTicks, self.xBobO, self.xBob));
			double lagY = LAG * (self.getViewYRot(partialTicks) - Mth.lerp(partialTicks, self.yBobO, self.yBob));
			return world(tip.rotateY(Math.toRadians(lagY)).rotateX(Math.toRadians(lagX)));
		}
		Vec3 offset = HELD.get(owner);
		return offset == null ? null : owner.getPosition(partialTicks).add(offset);
	}

	/** Un point vu par ses yeux, x à droite, y en haut, z vers lui, ramené dans le monde au même endroit de l'écran. */
	static Vec3 world(Vector3d point) {
		Camera camera = Minecraft.getInstance().gameRenderer.mainCamera();
		double wider = Math.tan(Math.toRadians(camera.getFov() / 2)) / Math.tan(Math.toRadians(HANDS_FOV / 2));
		Vector3f turned = camera.rotation().transform(new Vector3f((float) (point.x * wider), (float) (point.y * wider), (float) point.z));
		return camera.position().add(turned.x, turned.y, turned.z);
	}
}
