package com.norako.fracturia.client.dimension.sift.entity.warden;

import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.Keyframe;
import net.minecraft.client.animation.KeyframeAnimations;
import org.joml.Vector3f;

/**
 * Construit une animation du Warden. Quatre nombres par pose : l'instant en secondes, puis x, y et z
 * (degrés pour turn, pixels pour move, y vers le haut).
 */
final class WardenClip {
	private final AnimationDefinition.Builder builder;

	WardenClip(float seconds) {
		builder = AnimationDefinition.Builder.withLength(seconds);
	}

	WardenClip turn(String part, float... poses) {
		return add(part, AnimationChannel.Targets.ROTATION, KeyframeAnimations::degreeVec, poses);
	}

	WardenClip move(String part, float... poses) {
		return add(part, AnimationChannel.Targets.POSITION, KeyframeAnimations::posVec, poses);
	}

	AnimationDefinition build() {
		return builder.build();
	}

	/** L'animation recommence sans fin. */
	AnimationDefinition loop() {
		return builder.looping().build();
	}

	private WardenClip add(String part, AnimationChannel.Target target, Conversion conversion, float... poses) {
		Keyframe[] keys = new Keyframe[poses.length / 4];
		for (int i = 0; i < keys.length; i++) {
			keys[i] = new Keyframe(poses[i * 4], conversion.vector(poses[i * 4 + 1], poses[i * 4 + 2], poses[i * 4 + 3]),
				AnimationChannel.Interpolations.LINEAR);
		}
		builder.addAnimation(part, new AnimationChannel(target, keys));
		return this;
	}

	@FunctionalInterface
	private interface Conversion {
		Vector3f vector(float x, float y, float z);
	}
}
