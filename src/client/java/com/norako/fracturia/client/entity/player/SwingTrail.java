package com.norako.fracturia.client.entity.player;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.norako.fracturia.client.entity.player.GesturePose.Hold;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3d;
import org.jspecify.annotations.Nullable;

/**
 * L'air que fend une arme : une traînée derrière sa pointe, d'autant plus nette que le coup est rapide.
 *
 * @param slices ce que l'arme a balayé, du plus récent au plus ancien
 */
public record SwingTrail(List<Slice> slices, int color) {
	public static final RenderStateDataKey<SwingTrail> KEY = RenderStateDataKey.create(() -> "fracturia:swing_trail");

	/** Combien de fois on regarde en arrière, et de combien de secondes à chaque fois. */
	static final int LOOKS = 16;
	static final double LOOK_BACK = 0.01;

	/** Vitesse de la pointe, en pixels par seconde : la traînée apparaît, puis elle est entière. */
	private static final double VISIBLE = 80;
	private static final double FULL = 210;
	private static final double ALPHA = 0.85;
	private static final int BANDS = 4;

	/** Une arme à un instant : les deux bouts de ce qui laisse une traînée, et à quel point elle est forte. */
	record Slice(Vector3d inner, Vector3d outer, float strength) {
	}

	/** Ce qui laisse une traînée sur une arme, en pixels depuis la main. */
	enum Edge {
		SWORD(8, 16.5, 0xE8F0FF), MACE(8.5, 18, 0xE8F0FF), SPEAR(20, 31, 0xE8F0FF), TRIDENT(9.5, 17, 0xBEF0EB);

		private final double from;
		private final double to;
		private final int color;

		Edge(double from, double to, int color) {
			this.from = from;
			this.to = to;
			this.color = color;
		}

		static @Nullable Edge of(ItemStack item) {
			return switch (HeldShape.of(item, false)) {
				case BLADE -> SWORD;
				case MACE -> MACE;
				case SPEAR -> SPEAR;
				case TRIDENT -> TRIDENT;
				case null, default -> null;
			};
		}

		/**
		 * @param holds comment l'arme était tenue, du plus récent au plus ancien, à {@link #LOOK_BACK} d'intervalle
		 * @param pixel la taille d'un pixel de l'arme dans ce repère
		 * @param unit  la taille d'un pixel dans le repère du dessin, en blocs
		 */
		@Nullable SwingTrail trail(List<Hold> holds, double pixel, double unit) {
			List<Slice> slices = new ArrayList<>();
			boolean seen = false;
			for (int i = 0; i + 1 < holds.size(); i++) {
				Vector3d tip = at(holds.get(i), to * pixel);
				double speed = tip.distance(at(holds.get(i + 1), to * pixel)) / pixel / LOOK_BACK;
				float strength = (float) (Math.clamp((speed - VISIBLE) / (FULL - VISIBLE), 0, 1) * (1 - (double) i / (holds.size() - 1)));
				seen |= strength > 0.02F;
				slices.add(new Slice(at(holds.get(i), from * pixel).mul(unit), tip.mul(unit), strength));
			}
			return seen ? new SwingTrail(slices, color) : null;
		}

		private static Vector3d at(Hold hold, double distance) {
			return new Vector3d(hold.direction()).normalize(distance).add(hold.point());
		}
	}

	/** De la lumière pure, qui éclaircit ce qu'il y a derrière : elle se voit des deux côtés. */
	void submit(PoseStack poseStack, SubmitNodeCollector collector) {
		collector.order(1).submitCustomGeometry(poseStack, RenderTypes.lightning(), (pose, buffer) -> {
			for (int i = 0; i + 1 < slices.size(); i++) {
				Slice now = slices.get(i);
				Slice before = slices.get(i + 1);
				if (now.strength > 0 || before.strength > 0) {
					for (int band = 0; band < BANDS; band++) {
						corner(pose, buffer, now, band);
						corner(pose, buffer, now, band + 1);
						corner(pose, buffer, before, band + 1);
						corner(pose, buffer, before, band);

						corner(pose, buffer, before, band);
						corner(pose, buffer, before, band + 1);
						corner(pose, buffer, now, band + 1);
						corner(pose, buffer, now, band);
					}
				}
			}
		});
	}

	private void corner(PoseStack.Pose pose, VertexConsumer buffer, Slice slice, int band) {
		double along = (double) band / BANDS;
		Vector3d at = slice.inner.lerp(slice.outer, along, new Vector3d());
		float alpha = (float) (ALPHA * slice.strength * Math.pow(along, 1.2));
		buffer.addVertex(pose, (float) at.x, (float) at.y, (float) at.z).setColor(ARGB.color(alpha, color));
	}
}
