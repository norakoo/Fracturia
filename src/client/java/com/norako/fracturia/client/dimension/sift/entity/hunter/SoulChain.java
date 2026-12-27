package com.norako.fracturia.client.dimension.sift.entity.hunter;

import com.norako.fracturia.client.dimension.sift.entity.harmonizer.LightShapes;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** Dessine la chaîne magique du Hunter : des maillons de lumière, un grappin au bout, et les tours qui lient sa proie. Les mesures sont en blocs. */
final class SoulChain {
	private static final float LINK_LENGTH = 0.32F;
	private static final float LINK_WIDTH = 0.2F;
	private static final float LINK_THICKNESS = 0.062F;
	/** Distance entre deux maillons : ils se croisent un peu. */
	private static final float LINK_SPACING = 0.27F;
	private static final float HALO = 0.32F;

	private static final int HOOKS = 3;
	private static final int BINDING_LINKS = 13;
	private static final int SEAL_MARKS = 6;
	private static final Vector3f UP = new Vector3f(0.0F, 1.0F, 0.0F);
	private static final Vector3f EAST = new Vector3f(1.0F, 0.0F, 0.0F);
	private static final Vector3f NORTH = new Vector3f(0.0F, 0.0F, -1.0F);

	private SoulChain() {
	}

	/** Trois directions à angle droit, dont la dernière suit la chaîne. */
	private record Frame(Vector3f side, Vector3f over, Vector3f along) {
		private static Frame of(Vector3f way, float roll) {
			Vector3f along = new Vector3f(way).normalize();
			Vector3f flat = new Vector3f(along).cross(UP);
			flat = flat.lengthSquared() < 1.0E-4F ? new Vector3f(EAST) : flat.normalize();
			Vector3f high = new Vector3f(along).cross(flat);
			float cos = Mth.cos(roll);
			float sin = Mth.sin(roll);
			return new Frame(new Vector3f(flat).mul(cos).add(new Vector3f(high).mul(sin)), new Vector3f(high).mul(cos).sub(new Vector3f(flat).mul(sin)), along);
		}

		private Vector3f at(Vector3f from, float side, float over, float along) {
			return new Vector3f(from).add(new Vector3f(this.side).mul(side)).add(new Vector3f(this.over).mul(over)).add(new Vector3f(this.along).mul(along));
		}
	}

	/**
	 * La chaîne le long de ces points, de la main au grappin.
	 *
	 * @param halo dessiné après elle : la lumière cache ce qu'elle entoure quand elle passe en premier
	 */
	static void draw(LightShapes light, LightShapes halo, Vector3f[] path, float age, boolean hooked) {
		float[] reached = new float[path.length];
		for (int i = 1; i < path.length; i++) {
			reached[i] = reached[i - 1] + path[i].distance(path[i - 1]);
			halo.rod(true, path[i - 1], path[i], HALO, HunterColors.CYAN, 0.12F);
		}
		float length = reached[path.length - 1];
		int links = (int) (length / LINK_SPACING);
		int segment = path.length - 1;
		for (int i = 0; i < links; i++) {
			// On compte depuis le bout : les maillons ne glissent pas quand la chaîne s'allonge
			float at = length - (i + 0.7F) * LINK_SPACING;
			while (segment > 1 && reached[segment - 1] > at) {
				segment--;
			}
			Vector3f from = path[segment - 1];
			Vector3f way = new Vector3f(path[segment]).sub(from);
			float share = Mth.clamp((at - reached[segment - 1]) / Math.max(1.0E-4F, reached[segment] - reached[segment - 1]), 0.0F, 1.0F);
			link(light, new Vector3f(way).mul(share).add(from), Frame.of(way, i % 2 * Mth.HALF_PI), shimmer(i, age), 1.0F);
		}
		if (hooked) {
			Vector3f end = path[path.length - 1];
			hook(light, halo, end, Frame.of(new Vector3f(end).sub(path[path.length - 2]), age * 0.45F));
		}
	}

	private static int shimmer(int index, float age) {
		float glint = 0.5F + 0.5F * Mth.sin(age * 1.1F + index * 0.8F);
		return index % 2 == 0
			? ARGB.srgbLerp(glint, ARGB.opaque(HunterColors.WATER), ARGB.opaque(HunterColors.MINT))
			: ARGB.srgbLerp(glint, ARGB.opaque(HunterColors.TEAL), ARGB.opaque(HunterColors.CYAN));
	}

	/** Un maillon est un cadre de quatre barres. */
	private static void link(LightShapes light, Vector3f center, Frame frame, int color, float scale) {
		float width = LINK_WIDTH * scale / 2.0F;
		float length = LINK_LENGTH * scale / 2.0F;
		float thin = LINK_THICKNESS * scale / 2.0F;
		for (int end = -1; end <= 1; end += 2) {
			bar(light, frame.at(center, end * width, 0.0F, 0.0F), frame, thin, thin, length, color);
			bar(light, frame.at(center, 0.0F, 0.0F, end * length), frame, width + thin, thin, thin, color);
		}
	}

	private static void bar(LightShapes light, Vector3f center, Frame frame, float side, float over, float along, int color) {
		light.box(false, center, new Vector3f(frame.side).mul(side), new Vector3f(frame.over).mul(over), new Vector3f(frame.along).mul(along), color, 1.0F);
	}

	private static void hook(LightShapes light, LightShapes halo, Vector3f at, Frame frame) {
		light.cube(false, at, 0.2F, 0.6F, HunterColors.WHITE, 1.0F);
		halo.ball(at, 0.38F, HunterColors.CYAN, 0.5F);
		for (int i = 0; i < HOOKS; i++) {
			float angle = Mth.TWO_PI * i / HOOKS;
			float side = Mth.cos(angle);
			float over = Mth.sin(angle);
			Vector3f elbow = frame.at(at, side * 0.29F, over * 0.29F, 0.26F);
			light.rod(false, at, elbow, 0.09F, HunterColors.ORANGE, 1.0F);
			light.rod(false, elbow, frame.at(at, side * 0.13F, over * 0.13F, 0.5F), 0.07F, HunterColors.CREAM, 1.0F);
		}
	}

	/**
	 * Une proie est prise : deux tours de chaîne autour d'elle et un sceau au sol.
	 *
	 * @param power de 0, rien, à 1, bien serrée
	 */
	static void bind(LightShapes light, Vector3f feet, float width, float height, float age, float power) {
		float radius = width / 2.0F + 0.2F;
		int links = Math.max(8, Math.round(BINDING_LINKS * radius / 0.5F));
		for (int turn = 0; turn < 2; turn++) {
			for (int i = 0; i < links * power; i++) {
				float angle = Mth.TWO_PI * i / links + (turn == 0 ? age : -age) * 0.11F;
				Vector3f at = new Vector3f(Mth.cos(angle) * radius, height * (0.3F + 0.25F * turn) + 0.07F * Mth.sin(2.0F * angle), Mth.sin(angle) * radius).add(feet);
				link(light, at, Frame.of(new Vector3f(-Mth.sin(angle), 0.02F, Mth.cos(angle)), i % 2 * Mth.HALF_PI), shimmer(i, age), 0.8F);
			}
		}
		Vector3f ground = new Vector3f(0.0F, 0.02F, 0.0F).add(feet);
		light.ring(ground, EAST, NORTH, (radius + 0.3F) * power, 0.03F, 0.08F, 36, 0.0F, HunterColors.WATER, 0.9F * power);
		light.ring(ground, EAST, NORTH, (radius + 0.55F) * power, 0.03F, 0.05F, 36, 0.0F, HunterColors.WATER, 0.9F * power);
		for (int i = 0; i < SEAL_MARKS; i++) {
			float angle = Mth.TWO_PI * i / SEAL_MARKS - age * 0.08F;
			float away = (radius + 0.43F) * power;
			light.cube(false, new Vector3f(Mth.cos(angle) * away, 0.05F, Mth.sin(angle) * away).add(feet), 0.12F * power, angle, HunterColors.AMBER, 1.0F);
		}
	}

	/** La chaîne éclate en maillons. @param burst de 0, le choc, à 1, plus rien */
	static void shatter(LightShapes light, Vector3f feet, float height, float burst) {
		for (int i = 0; i < 24; i++) {
			float angle = i * 2.4F;
			float speed = 1.2F + 1.6F * Mth.frac(i * 0.618F);
			float lift = height * 0.45F + 2.4F * Mth.frac(i * 0.37F) * burst - 3.0F * burst * burst;
			Vector3f at = new Vector3f(Mth.cos(angle) * (0.4F + speed * burst), Math.max(0.05F, lift), Mth.sin(angle) * (0.4F + speed * burst)).add(feet);
			Vector3f way = new Vector3f(Mth.cos(angle * 3.0F + burst * 6.0F), Mth.sin(burst * 9.0F + i), Mth.sin(angle * 3.0F + burst * 6.0F) + 0.1F);
			link(light, at, Frame.of(way, i), shimmer(i, burst * 10.0F), 0.9F * (1.0F - burst));
		}
	}
}
