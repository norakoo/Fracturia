package com.norako.fracturia.client.dimension.sift.entity.warden;

import com.norako.fracturia.dimension.sift.entity.warden.WardenAction;
import com.norako.fracturia.dimension.sift.entity.warden.WardenMove;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.entity.state.WardenRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.warden.Warden;
import org.jspecify.annotations.Nullable;

/**
 * Où en est un Warden dans son mouvement, au moment de le dessiner.
 *
 * @param move    {@code null} s'il ne fait rien de particulier, ou s'il est mort
 * @param seconds temps écoulé depuis le début du mouvement ou de sa mort
 */
public record WardenMotion(@Nullable WardenMove move, boolean dead, float seconds) {
	public static final RenderStateDataKey<WardenMotion> KEY = RenderStateDataKey.create(() -> "fracturia:warden_motion");
	public static final WardenMotion NONE = new WardenMotion(null, false, 0.0F);

	/** Battements du cœur, en secondes, pendant la charge de l'onde sonique puis pendant la mort. */
	private static final float[] CHARGE_BEATS = {0.3F, 0.72F, 1.05F, 1.29F, 1.46F, 1.6F};
	private static final float[] DEATH_BEATS = {0.0F, 0.4F, 0.72F, 0.98F, 1.2F, 1.38F, 1.52F, 1.64F, 1.75F};
	private static final float BEAT = 0.35F;

	public static void extract(Warden warden, WardenRenderState state, float partialTicks) {
		WardenMotion motion = of(warden, partialTicks);
		state.setData(KEY, motion);
		// Le jeu lance encore sa propre animation d'onde sonique : la nôtre la remplace.
		state.sonicBoomAnimationState.stop();
		stopFinished(state);
		if (motion.dead) {
			state.roarAnimationState.stop();
			state.sniffAnimationState.stop();
			state.emergeAnimationState.stop();
			state.diggingAnimationState.stop();
			// Sans cela, il basculerait sur le côté, tout rouge, comme les autres créatures.
			state.deathTime = 0.0F;
			state.hasRedOverlay = warden.hurtTime > 0;
			state.heartAnimation = pulse(DEATH_BEATS, motion.seconds);
		} else if (motion.move == WardenMove.SONIC_BOOM) {
			state.heartAnimation = Math.max(state.heartAnimation, pulse(CHARGE_BEATS, motion.seconds));
		}
	}

	/** Le jeu n'arrête jamais ces animations : interrompues, elles se mélangeaient aux suivantes. */
	private static void stopFinished(WardenRenderState state) {
		if (!state.hasPose(Pose.EMERGING)) {
			state.emergeAnimationState.stop();
		}
		if (!state.hasPose(Pose.SNIFFING)) {
			state.sniffAnimationState.stop();
		}
		if (!state.hasPose(Pose.ROARING)) {
			state.roarAnimationState.stop();
		}
	}

	public static WardenMotion of(Warden warden, float partialTicks) {
		if (warden.deathTime > 0) {
			return new WardenMotion(null, true, (warden.deathTime + partialTicks) / 20.0F);
		}
		WardenAction action = WardenAction.of(warden);
		if (action == null) {
			return NONE;
		}
		float seconds = (action.elapsed(warden) + partialTicks) / 20.0F;
		return new WardenMotion(action.move(), false, Mth.clamp(seconds, 0.0F, action.move().seconds()));
	}

	/** Le cœur s'allume d'un coup à chaque battement, puis s'éteint. */
	private static float pulse(float[] beats, float seconds) {
		float light = 0.0F;
		for (float beat : beats) {
			if (seconds >= beat) {
				light = Math.max(light, 1.0F - (seconds - beat) / BEAT);
			}
		}
		return light;
	}
}
