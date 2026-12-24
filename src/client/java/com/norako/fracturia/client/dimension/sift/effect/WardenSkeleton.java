package com.norako.fracturia.client.dimension.sift.effect;

import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.client.dimension.sift.entity.WardenAttackAnimations;
import com.norako.fracturia.client.dimension.sift.entity.WardenLifeAnimations;
import com.norako.fracturia.dimension.sift.entity.WardenMove;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Vector3f;

/**
 * Un squelette de Warden jamais dessiné, qui rejoue ses animations pour savoir où sont ses mains, sa gueule et son cœur.
 * Les positions sont en blocs depuis ses pieds : y vers le haut, et il regarde vers les z négatifs.
 */
final class WardenSkeleton {
	/** Un point fixé à une partie du corps, en pixels du modèle. */
	enum Spot {
		RIGHT_WRIST("right_arm", 0.0F, 15.0F, -4.0F),
		RIGHT_CLAW("right_arm", 0.0F, 31.0F, -4.0F),
		LEFT_WRIST("left_arm", 0.0F, 15.0F, -4.0F),
		LEFT_CLAW("left_arm", 0.0F, 31.0F, -4.0F),
		MOUTH("head", 0.0F, -5.0F, -6.0F),
		HEART("body", 0.0F, -3.0F, -5.0F);

		private final String part;
		private final float x;
		private final float y;
		private final float z;

		Spot(String part, float x, float y, float z) {
			this.part = part;
			this.x = x / 16.0F;
			this.y = y / 16.0F;
			this.z = z / 16.0F;
		}
	}

	private static final Map<WardenMove, AnimationDefinition> ANIMATIONS = new EnumMap<>(Map.of(
		WardenMove.STRIKE_RIGHT, WardenAttackAnimations.STRIKE_RIGHT,
		WardenMove.STRIKE_LEFT, WardenAttackAnimations.STRIKE_LEFT,
		WardenMove.SWEEP, WardenAttackAnimations.SWEEP,
		WardenMove.SLAM, WardenAttackAnimations.SLAM,
		WardenMove.SCREAM, WardenAttackAnimations.SCREAM,
		WardenMove.SONIC_BOOM, WardenAttackAnimations.SONIC_BOOM,
		WardenMove.STUN, WardenAttackAnimations.STUN,
		WardenMove.BURROW, WardenLifeAnimations.DIG,
		WardenMove.SURFACE, WardenLifeAnimations.SURFACE
	));
	private static final Map<WardenMove, KeyframeAnimation> BAKED = new EnumMap<>(WardenMove.class);
	private static ModelPart root;

	private WardenSkeleton() {
	}

	static Vector3f find(WardenMove move, float seconds, Spot spot) {
		if (root == null) {
			root = Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.WARDEN);
		}
		root.getAllParts().forEach(ModelPart::resetPose);
		BAKED.computeIfAbsent(move, key -> ANIMATIONS.get(key).bake(root)).apply((long) (seconds * 1000.0F), 1.0F);

		PoseStack pose = new PoseStack();
		// Même repère que LivingEntityRenderer.
		pose.scale(-1.0F, -1.0F, 1.0F);
		pose.translate(0.0F, -1.501F, 0.0F);
		root.translateAndRotate(pose);
		ModelPart bone = root.getChild("bone");
		bone.translateAndRotate(pose);
		ModelPart body = bone.getChild("body");
		body.translateAndRotate(pose);
		if (!spot.part.equals("body")) {
			body.getChild(spot.part).translateAndRotate(pose);
		}
		return pose.last().pose().transformPosition(spot.x, spot.y, spot.z, new Vector3f());
	}
}
