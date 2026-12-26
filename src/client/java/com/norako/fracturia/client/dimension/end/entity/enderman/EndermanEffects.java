package com.norako.fracturia.client.dimension.end.entity.enderman;

import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.client.dimension.sift.entity.harmonizer.LightShapes;
import com.norako.fracturia.client.entity.corruption.CorruptedLook;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EndermanRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3d;
import org.joml.Vector3f;

/** Les lumières de l'Enderman : ses yeux, les silhouettes qu'il laisse derrière lui et la traînée de ses griffes. */
public final class EndermanEffects {
	/** Au-delà, en blocs, la lueur des yeux ne se voit plus. */
	private static final double HALO_RANGE = 40.0;

	private static final int BLACK = 0x07060A;
	private static final int SHARDS = 7;
	private static final int[] SHARD_COLORS = {0xCD46FA, 0xEC96FF, 0x8C1EBE, 0x60148C};

	private static final int TRAIL_STEPS = 16;
	private static final int TRAIL_BANDS = 5;
	private static final double TRAIL_END = 0.36;
	private static final double TRAIL_TIME = 0.21;

	/** Ses couleurs : normales, ou celles de l'Enderman corrompu. */
	private record Palette(int eye, int iris, int halo, int ghost, int ghostEye) {
		static final Palette NORMAL = new Palette(0xEC96FF, 0x9600CD, 0xD65AFF, 0x9632EB, 0xFFAAFF);
		static final Palette CORRUPTED = new Palette(0x29DFEB, 0xE6FFFB, 0x29C8EB, 0x1E8CC8, 0x9DFFF5);
	}

	private EndermanEffects() {
	}

	public static void submit(EndermanRenderState state, PoseStack poseStack, SubmitNodeCollector collector) {
		EndermanView view = state.getData(EndermanView.KEY);
		if (view == null) {
			return;
		}
		Palette palette = CorruptedLook.complete(state) != null ? Palette.CORRUPTED : Palette.NORMAL;
		LightShapes light = new LightShapes();
		if (!state.isInvisible) {
			for (EndermanView.Ghost ghost : view.ghosts()) {
				ghost(light, ghost, view, state, palette);
			}
			flash(light, view, palette);
		}
		if (view.claw() != 0) {
			trail(light, view, palette);
		}
		LightShapes eyes = new LightShapes();
		// À part, et dessinés après : sur le bord d'un œil, ils passeraient derrière lui.
		LightShapes irises = new LightShapes();
		boolean halo = state.distanceToCameraSq < HALO_RANGE * HALO_RANGE;
		eye(eyes, irises, light, view, EndermanPart.LEFT_EYE, EndermanPart.LEFT_IRIS, palette, halo, !state.isInvisible);
		eye(eyes, irises, light, view, EndermanPart.RIGHT_EYE, EndermanPart.RIGHT_IRIS, palette, halo, !state.isInvisible);

		poseStack.pushPose();
		poseStack.scale(0.0625F, 0.0625F, 0.0625F);
		eyes.submit(poseStack, collector.order(3));
		irises.submit(poseStack, collector.order(4));
		light.submit(poseStack, collector.order(5));
		poseStack.popPose();
	}

	/** L'œil dessiné sur la texture est caché par une plaque noire : le nôtre cligne, et son iris bouge. */
	private static void eye(LightShapes eyes, LightShapes irises, LightShapes light, EndermanView view, EndermanPart eye, EndermanPart iris, Palette palette,
			boolean halo, boolean plate) {
		if (plate) {
			box(eyes, false, view.parts()[EndermanPart.HEAD.ordinal()], eye.pivot[0], -3.5, -7, 1.52, 0.52, 0.02, BLACK, 1);
		}
		Matrix4f place = view.parts()[eye.ordinal()];
		box(eyes, false, place, 0, 0, 0, 1.5, 0.5, 0.04, palette.eye, 1);
		box(irises, false, view.parts()[iris.ordinal()], 0, 0, 0, 0.5, 0.5, 0.05, palette.iris, 1);
		if (halo) {
			double open = Math.min(1, view.pose().get(eye)[EndermanPose.HEIGHT]);
			for (int layer = 1; layer <= 3; layer++) {
				box(light, true, place, 0, 0, -0.1, 1.5 + 0.5 * layer, 0.5 + 0.45 * layer, 0.1 * layer, palette.halo, 0.09F * (float) open);
			}
		}
	}

	/** Seuls les morceaux qui ont bougé laissent une trace ; ils se dispersent en s'effaçant. */
	private static void ghost(LightShapes light, EndermanView.Ghost ghost, EndermanView view, EndermanRenderState state, Palette palette) {
		Matrix4f shift = new Matrix4f().translation((float) (ghost.at().x - state.x) * 16, (float) (ghost.at().y - state.y) * 16, (float) (ghost.at().z - state.z) * 16);
		float moved = 0;
		for (EndermanPart part : EndermanPart.ALL) {
			double[] box = part.box;
			if (box == null || part == EndermanPart.BLOCK && !ghost.carrying()) {
				continue;
			}
			Matrix4f place = new Matrix4f(shift).mul(ghost.parts()[part.ordinal()]);
			double x = box[0] + box[3] / 2;
			double y = box[1] + box[4] / 2;
			double z = box[2] + box[5] / 2;
			Vector3f from = place.transformPosition(new Vector3f((float) x, (float) y, (float) z));
			Vector3f to = view.parts()[part.ordinal()].transformPosition(new Vector3f((float) x, (float) y, (float) z));
			float strength = (float) Curve.smooth(from.distance(to), 0.8, 4.5);
			if (part == EndermanPart.HEAD) {
				moved = strength;
			}
			if (strength > 0.05F) {
				int seed = ghost.seed() * 7 + part.ordinal() * 13;
				float spread = 1 - ghost.fade();
				place.translateLocal((random(seed) - 0.5F) * 7 * spread, (random(seed + 1) - 0.5F) * 1.5F * spread, (random(seed + 2) - 0.5F) * 7 * spread);
				box(light, false, place, x, y, z, box[3] / 2, box[4] / 2, box[5] / 2, palette.ghost, 0.42F * ghost.fade() * strength);
			}
		}
		if (moved > 0.05F) {
			box(light, false, new Matrix4f(shift).mul(ghost.parts()[EndermanPart.LEFT_EYE.ordinal()]), 0, 0, 0, 1.6, 0.75, 0.3, palette.ghostEye, 0.8F * ghost.fade() * moved);
			box(light, false, new Matrix4f(shift).mul(ghost.parts()[EndermanPart.RIGHT_EYE.ordinal()]), 0, 0, 0, 1.6, 0.75, 0.3, palette.ghostEye, 0.8F * ghost.fade() * moved);
			shards(light, ghost, shift, moved);
		}
	}

	/** Des éclats violets là où il était. */
	private static void shards(LightShapes light, EndermanView.Ghost ghost, Matrix4f shift, float moved) {
		Matrix4f torso = new Matrix4f(shift).mul(ghost.parts()[EndermanPart.TORSO.ordinal()]);
		float spread = 1 - ghost.fade();
		for (int i = 0; i < SHARDS; i++) {
			int seed = ghost.seed() * 31 + i * 5;
			float turn = Mth.TWO_PI * random(seed);
			float away = 3 + 9 * spread * random(seed + 1);
			Vector3f at = torso.transformPosition(new Vector3f(0, 16 - 34 * random(seed + 2), 0));
			at.add(Mth.cos(turn) * away, 4 * spread, Mth.sin(turn) * away);
			light.cube(false, at, 1.7F * ghost.fade() * (0.5F + random(seed + 3)) * moved, spread * 4 * random(seed + 4), SHARD_COLORS[i % SHARD_COLORS.length], 0.9F);
		}
	}

	/** Il luit un court instant quand il réapparaît. */
	private static void flash(LightShapes light, EndermanView view, Palette palette) {
		if (view.flash() <= 0) {
			return;
		}
		for (EndermanPart part : EndermanPart.ALL) {
			double[] box = part.box;
			if (box != null && part != EndermanPart.BLOCK) {
				box(light, true, view.parts()[part.ordinal()], box[0] + box[3] / 2, box[1] + box[4] / 2, box[2] + box[5] / 2,
					box[3] / 2 + 0.05, box[4] / 2 + 0.05, box[5] / 2 + 0.05, palette.ghost, 0.3F * view.flash());
			}
		}
	}

	/** La nappe de lumière balayée par le bras, calculée une seule fois. */
	private static final class Trail {
		static final Vector3f[][] SHAPE = sweep();

		private static Vector3f[][] sweep() {
			Vector3f[][] shape = new Vector3f[TRAIL_STEPS + 1][TRAIL_BANDS + 1];
			for (int i = 0; i <= TRAIL_STEPS; i++) {
				EndermanPose pose = EndermanGestures.CLAW.at(TRAIL_END - TRAIL_TIME + TRAIL_TIME * i / TRAIL_STEPS);
				Vector3d elbow = pose.locate(EndermanPart.RIGHT_FOREARM, 0, 2, 0);
				Vector3d hand = pose.locate(EndermanPart.RIGHT_FOREARM, 0, 15.5, 0);
				for (int j = 0; j <= TRAIL_BANDS; j++) {
					shape[i][j] = new Vector3f(new Vector3d(elbow).lerp(hand, (double) j / TRAIL_BANDS));
				}
			}
			return shape;
		}
	}

	private static void trail(LightShapes light, EndermanView view, Palette palette) {
		// La nappe part du sol du modèle : on remonte de la racine à celui-ci.
		Matrix4f place = new Matrix4f(view.parts()[EndermanPart.ROOT.ordinal()]).translate(0, -24, 0).scale(Math.signum(view.claw()), 1, 1);
		float strength = Math.abs(view.claw());
		for (int i = 0; i < TRAIL_STEPS; i++) {
			for (int j = 0; j < TRAIL_BANDS; j++) {
				Vector3f a = place.transformPosition(new Vector3f(Trail.SHAPE[i][j]));
				Vector3f b = place.transformPosition(new Vector3f(Trail.SHAPE[i + 1][j]));
				Vector3f c = place.transformPosition(new Vector3f(Trail.SHAPE[i + 1][j + 1]));
				Vector3f d = place.transformPosition(new Vector3f(Trail.SHAPE[i][j + 1]));
				Vector3f along = new Vector3f(b).add(c).sub(a).sub(d).mul(0.25F);
				Vector3f across = new Vector3f(c).add(d).sub(a).sub(b).mul(0.25F);
				Vector3f thick = new Vector3f(along).cross(across);
				if (along.lengthSquared() < 0.006F || thick.lengthSquared() < 1.0E-4F) {
					continue;
				}
				float age = (i + 1.0F) / TRAIL_STEPS;
				float edge = (j + 1.0F) / TRAIL_BANDS;
				float alpha = 0.5F * strength * (float) Math.pow(age, 1.6) * (0.35F + 0.65F * edge);
				light.box(true, new Vector3f(a).add(b).add(c).add(d).mul(0.25F), along, across, thick.normalize().mul(0.12F),
					ARGB.srgbLerp(age * edge, palette.ghost, palette.eye), alpha);
			}
		}
	}

	private static void box(LightShapes shapes, boolean lit, Matrix4f place, double x, double y, double z, double width, double height, double depth, int color, float alpha) {
		shapes.box(lit, place.transformPosition(new Vector3f((float) x, (float) y, (float) z)),
			place.transformDirection(new Vector3f((float) width, 0, 0)), place.transformDirection(new Vector3f(0, (float) height, 0)),
			place.transformDirection(new Vector3f(0, 0, (float) depth)), color, alpha);
	}

	private static float random(int seed) {
		int mixed = seed * 0x45D9F3B;
		mixed = (mixed ^ mixed >>> 16) * 0x45D9F3B;
		return ((mixed ^ mixed >>> 16) & 0xFFFF) / 65536.0F;
	}
}
