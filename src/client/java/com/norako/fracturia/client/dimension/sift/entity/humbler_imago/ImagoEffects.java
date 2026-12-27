package com.norako.fracturia.client.dimension.sift.entity.humbler_imago;

import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.client.dimension.sift.entity.harmonizer.LightShapes;
import com.norako.fracturia.dimension.sift.entity.humbler_imago.HumblerImago;
import com.norako.fracturia.dimension.sift.entity.humbler_imago.HumblerImagoAction;
import com.norako.fracturia.dimension.sift.entity.humbler_imago.ImagoAim;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Les lumières qui accompagnent les actions de l'Humbler Imago : son rugissement, la patte qui chauffe, l'impact, son dos qui se gorge
 * de spores, et les étoiles quand il est étourdi. Tout se calcule à partir du temps écoulé.
 */
record ImagoEffects(HumblerImagoAction action, float ticks, Vector3f head, Vector3f strike, float yaw) {
	private static final float ROAR = 81.0F;
	private static final float ROAR_INTERVAL = 7.0F;
	private static final float ROAR_LIFE = 12.0F;
	private static final float MYRIAD_ROAR = 4.0F;
	private static final float IMPACT = 28.0F;
	private static final int CRACKS = 9;
	private static final int STARS = 6;
	private static final int EMBERS = 12;

	/** Place de sa tête au repos et quand il est effondré : distance devant le trou, et hauteur, en blocs. */
	private static final double HEAD_AHEAD = 10.0;
	private static final double HEAD_HEIGHT = 2.7;
	private static final double SLUMPED_HEIGHT = 1.4;

	static ImagoEffects of(HumblerImago imago, float partialTick) {
		HumblerImagoAction action = imago.action();
		if (action == HumblerImagoAction.NONE) {
			return null;
		}
		boolean slumped = action == HumblerImagoAction.STUN_FALL || action == HumblerImagoAction.STUN;
		Vec3 center = imago.position();
		ImagoAim aim = imago.aim();
		Vec3 strike = aim == null ? center : imago.around(aim.angle(), aim.distance());
		return new ImagoEffects(action, imago.actionTicks() + partialTick,
			imago.point(0.0, HEAD_AHEAD + imago.crawl()).subtract(center).add(0.0, slumped ? SLUMPED_HEIGHT : HEAD_HEIGHT, 0.0).toVector3f(),
			strike.subtract(center).toVector3f(), imago.yBodyRot * Mth.DEG_TO_RAD);
	}

	void submit(PoseStack poseStack, OrderedSubmitNodeCollector collector) {
		LightShapes shapes = new LightShapes();
		switch (action) {
			case SPAWN -> {
				for (int i = 0; i < 3; i++) {
					roar(shapes, ticks - ROAR - i * ROAR_INTERVAL);
				}
			}
			case MYRIAD_STOMPS -> roar(shapes, ticks - MYRIAD_ROAR);
			case LIMB_IMPACT -> impact(shapes);
			case TOXIC_SPRAY -> back(shapes);
			case STUN -> stars(shapes, 1.0F);
			case STUN_FALL -> stars(shapes, Mth.clamp((ticks - 12.0F) / 6.0F, 0.0F, 1.0F));
			case STUN_RISE -> stars(shapes, Mth.clamp(1.0F - ticks / 6.0F, 0.0F, 1.0F));
			default -> {
			}
		}
		shapes.submit(poseStack, collector);
	}

	/** Une bulle d'air qui grandit devant sa gueule. */
	private void roar(LightShapes shapes, float age) {
		float way = age / ROAR_LIFE;
		if (way > 0.0F && way < 1.0F) {
			shapes.shell(head, 0.8F + 9.5F * way, ImagoColors.ROAR, 0.3F * (1.0F - way));
		}
	}

	private void impact(LightShapes shapes) {
		float since = ticks - IMPACT;
		if (since < 0.0F) {
			// Des braises montent de l'endroit qu'il va frapper : c'est le moment de s'écarter
			float warm = Mth.clamp((ticks - 10.0F) / 10.0F, 0.0F, 1.0F);
			for (int i = 0; i < EMBERS && warm > 0.0F; i++) {
				float rise = Mth.frac(ticks * 0.07F + i / (float) EMBERS);
				float angle = i * 2.4F;
				Vector3f at = new Vector3f(strike).add(Mth.cos(angle) * 1.6F, 0.1F + 1.8F * rise, Mth.sin(angle) * 1.6F);
				shapes.cube(false, at, 0.22F * warm * (1.0F - rise), ticks * 0.2F + i, ImagoColors.FIRE[i % 4], 1.0F);
			}
			return;
		}
		shapes.ball(new Vector3f(strike).add(0.0F, 0.6F, 0.0F), 1.0F + 0.6F * since, ImagoColors.FIRE[0], 0.95F - since * 0.36F);
		float left = 1.0F - Mth.smoothstep(Mth.clamp((since - 12.0F) / 14.0F, 0.0F, 1.0F));
		float grown = Math.min(1.0F, since / 1.6F);
		for (int i = 0; i < CRACKS && left > 0.0F; i++) {
			crack(shapes, i, 3.7F * grown, left);
		}
	}

	/** Une fissure brûlante qui part de l'impact en zigzag. */
	private void crack(LightShapes shapes, int index, float length, float left) {
		float angle = Mth.TWO_PI * (index + 0.6F * wave(index)) / CRACKS;
		Vector3f from = new Vector3f(strike).add(0.0F, 0.03F, 0.0F);
		for (int step = 0; step < 6; step++) {
			angle += 0.5F * (wave(index * 7 + step) - 0.5F);
			Vector3f to = new Vector3f(Mth.cos(angle), 0.0F, Mth.sin(angle)).mul(length / 6.0F * (0.6F + 0.8F * wave(index + 40))).add(from);
			shapes.rod(false, from, to, 0.2F * (1.0F - step / 6.0F) * left, step < 3 ? ImagoColors.FIRE[1] : ImagoColors.FIRE[3], 1.0F);
			from = to;
		}
	}

	/** Son dos se gorge de spores avant de les relâcher. */
	private void back(LightShapes shapes) {
		float full = Mth.smoothstep(Mth.clamp((ticks - 4.0F) / 18.0F, 0.0F, 1.0F)) * (1.0F - Mth.smoothstep(Mth.clamp((ticks - 27.0F) / 5.0F, 0.0F, 1.0F)));
		shapes.ball(new Vector3f(0.0F, 5.2F, 0.0F), 3.0F * full, ImagoColors.SPORES[2], 0.45F * full);
	}

	/** Des étoiles qui tournent au-dessus de sa tête. */
	private void stars(LightShapes shapes, float shown) {
		for (int i = 0; i < STARS; i++) {
			float angle = Mth.TWO_PI * i / STARS + ticks * 0.17F;
			Vector3f at = new Vector3f(Mth.cos(angle) * 1.9F, 1.9F + 0.25F * Mth.sin(2.0F * angle), Mth.sin(angle) * 1.6F).rotateY(-yaw).add(head);
			shapes.cube(false, at, 0.45F * shown, ticks * 0.1F + i, i % 2 == 0 ? ImagoColors.YELLOW : ImagoColors.PALE_YELLOW, 1.0F);
		}
	}

	/** Un nombre entre 0 et 1, toujours le même pour le même indice. */
	private static float wave(int index) {
		return Mth.frac(Mth.abs(Mth.sin(index * 12.9898F + 4.0F) * 437.585F));
	}
}
