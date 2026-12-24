package com.norako.fracturia.client.dimension.sift.entity.warden;

import com.norako.fracturia.dimension.sift.entity.warden.WardenMove;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.WardenRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.AnimationState;

/** Anime un modèle de Warden : repos, marche, mouvements de combat et mort. */
public final class WardenAnimator {
	/** Temps pour passer du repos à un mouvement, et inversement. */
	private static final float BLEND = 0.25F;
	/** Un cycle de marche fait deux blocs, soit 8 unités de {@code walkAnimationPos}. */
	private static final float WALK_SPEED = 1500.0F / 50.0F / 8.0F;
	private static final float WALK_SCALE = 3.0F;

	private final KeyframeAnimation idle;
	private final KeyframeAnimation walk;
	private final KeyframeAnimation death;
	private final Map<WardenMove, KeyframeAnimation> moves = new EnumMap<>(WardenMove.class);

	public WardenAnimator(ModelPart root) {
		idle = WardenLifeAnimations.IDLE.bake(root);
		walk = WardenLifeAnimations.WALK.bake(root);
		death = WardenLifeAnimations.DEATH.bake(root);
		moves.put(WardenMove.STRIKE_RIGHT, WardenAttackAnimations.STRIKE_RIGHT.bake(root));
		moves.put(WardenMove.STRIKE_LEFT, WardenAttackAnimations.STRIKE_LEFT.bake(root));
		moves.put(WardenMove.SWEEP, WardenAttackAnimations.SWEEP.bake(root));
		moves.put(WardenMove.SLAM, WardenAttackAnimations.SLAM.bake(root));
		moves.put(WardenMove.SCREAM, WardenAttackAnimations.SCREAM.bake(root));
		moves.put(WardenMove.SONIC_BOOM, WardenAttackAnimations.SONIC_BOOM.bake(root));
		moves.put(WardenMove.STUN, WardenAttackAnimations.STUN.bake(root));
		moves.put(WardenMove.BURROW, WardenLifeAnimations.DIG.bake(root));
		moves.put(WardenMove.SURFACE, WardenLifeAnimations.SURFACE.bake(root));
	}

	public void animate(WardenRenderState state, ModelPart head) {
		WardenMotion motion = state.getDataOrDefault(WardenMotion.KEY, WardenMotion.NONE);
		float calm = calm(state, motion);
		float walking = Math.min(1.0F, state.walkAnimationSpeed * WALK_SCALE);
		boolean strike = motion.move() != null && !motion.move().isPlanted();
		walk.applyWalk(state.walkAnimationPos, state.walkAnimationSpeed * (strike ? 1.0F : calm), WALK_SPEED, WALK_SCALE);
		idle.apply((long) (state.ageInTicks * 50.0F), calm * (1.0F - walking));

		long millis = (long) (motion.seconds() * 1000.0F);
		if (motion.dead()) {
			death.apply(millis, 1.0F);
		} else if (motion.move() != null) {
			moves.get(motion.move()).apply(millis, 1.0F);
		}
		if (motion.dead() || motion.move() == WardenMove.STUN || motion.move() == WardenMove.BURROW) {
			// Il ne regarde plus personne.
			head.xRot -= state.xRot * Mth.DEG_TO_RAD * (1.0F - calm);
			head.yRot -= state.yRot * Mth.DEG_TO_RAD * (1.0F - calm);
		}
	}

	/** 1 au repos, 0 en plein mouvement. */
	private static float calm(WardenRenderState state, WardenMotion motion) {
		float calm = 1.0F;
		if (motion.dead()) {
			calm = fade(motion.seconds(), Float.MAX_VALUE);
		} else if (motion.move() == WardenMove.BURROW) {
			calm = fade(motion.seconds(), Float.MAX_VALUE);
		} else if (motion.move() == WardenMove.SURFACE) {
			calm = 1.0F - Mth.clamp((motion.move().seconds() - motion.seconds()) / BLEND, 0.0F, 1.0F);
		} else if (motion.move() != null) {
			calm = fade(motion.seconds(), motion.move().seconds());
		}
		return calm * fade(state.roarAnimationState, state.ageInTicks, WardenAttackAnimations.ROAR.lengthInSeconds())
			* fade(state.sniffAnimationState, state.ageInTicks, WardenLifeAnimations.SNIFF.lengthInSeconds())
			* fade(state.emergeAnimationState, state.ageInTicks, SiftWardenAnimations.EMERGE.lengthInSeconds())
			* fade(state.diggingAnimationState, state.ageInTicks, WardenLifeAnimations.DIG.lengthInSeconds());
	}

	private static float fade(AnimationState animation, float ageInTicks, float length) {
		return animation.isStarted() ? fade(animation.getTimeInMillis(ageInTicks) / 1000.0F, length) : 1.0F;
	}

	private static float fade(float seconds, float length) {
		return 1.0F - Mth.clamp(Math.min(seconds, length - seconds) / BLEND, 0.0F, 1.0F);
	}
}
