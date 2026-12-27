package com.norako.fracturia.client.entity.player;

import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.client.entity.player.GesturePose.Hold;
import com.norako.fracturia.client.entity.player.HeldShape.Grip;
import com.norako.fracturia.client.entity.player.Strikes.OtherHand;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3d;
import org.joml.Matrix4d;
import org.joml.Matrix4f;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.jspecify.annotations.Nullable;

/**
 * Ses mains vues par ses yeux. Elles font exactement les gestes que les autres joueurs voient : la pose du corps est regardée
 * depuis sa tête, et l'objet y est amené depuis la place que le jeu lui donne. À l'écran : x à droite, y en haut, z vers lui.
 *
 * @param frame  le geste en cours, ou null
 * @param weight de 0 à 1 : à quel point le geste est là
 * @param angle  comment ce geste se présente à l'écran
 * @param crossbow son arbalète, s'il s'en sert, ou null
 * @param recent  où en était son coup juste avant, pour la traînée de son arme
 * @param raised de 0 à 1 : son bouclier est levé
 * @param shock  de 0 à 1 : son bouclier encaisse
 */
public record FirstPersonHands(@Nullable GestureFrame frame, double weight, ViewAngle angle, @Nullable CrossbowView crossbow, List<PlayerActions.Moment> recent, HandMotion motion, Matrix4f rightSway,
	Matrix4f leftSway, double ticks, float raised, float shock) {
	public static final RenderStateDataKey<FirstPersonHands> KEY = RenderStateDataKey.create(() -> "fracturia:first_person_hands");

	/** La place que le jeu donne à un objet. */
	private static final Vector3d USUAL = new Vector3d(0.56, -0.52, -0.72);
	/** Ses yeux, dans la pose du corps, en pixels ; et de combien ses mains sont poussées devant lui, en blocs. */
	private static final double EYES = 23.8;
	private static final double AHEAD = 0.56;
	/** Une main ramenée en arrière reste devant ses yeux. */
	private static final double NEAREST = 0.62;
	private static final double DEPTH = 0.8;
	/** Plus bas que cela, ses mains descendent moins, pour rester à l'écran. */
	private static final double LOW = -0.28;
	private static final double LOW_SHARE = 0.45;
	/** De même vers le haut, pour ne pas lui boucher la vue. */
	private static final double HIGH = 0.05;
	private static final double HIGH_SHARE = 0.4;
	/** D'où viennent ses bras à l'écran, à droite. */
	private static final Vector3d SHOULDER = new Vector3d(0.62, -1.1, 0.1);
	/** De l'épaule du modèle à son coude, puis au creux de la main. */
	private static final double UPPER_ARM = 4;
	private static final double HAND = UPPER_ARM + PlayerPose.FOREARM;
	private static final double PIXEL = 1.0 / 16;
	/** À l'écran, les objets sont un peu plus petits que dans la main d'un autre joueur. */
	private static final double ITEM_PIXEL = 0.8 * PIXEL;

	/** Un petit objet plat reste tourné vers lui, au lieu de se montrer par la tranche. */
	private static final double FLAT_TURN = 0.3;

	/** Au-delà de cette distance, en blocs, un bras s'allonge un peu : on n'en voit jamais le bout coupé. */
	private static final double LONGEST_ARM = 1.15;

	/** Un bras à l'écran : sa main, comment il est tourné, et de combien il s'allonge. */
	private record Arm(Vector3d hand, Quaterniond turn, double stretch) {
		Arm towards(Arm to, double amount) {
			return new Arm(hand.lerp(to.hand, amount, new Vector3d()), turn.slerp(to.turn, amount, new Quaterniond()), stretch + (to.stretch - stretch) * amount);
		}
	}

	/** Le geste du jeu ne doit pas s'ajouter au nôtre. */
	public boolean drives(HumanoidArm arm) {
		return frame != null && weight > 0 && frame.acting() == arm;
	}

	/** Le balancement de cette main, et l'objet qu'elle sort. */
	public void sway(PoseStack poseStack, InteractionHand hand, HumanoidArm arm, ItemStack shown) {
		boolean left = arm == HumanoidArm.LEFT;
		Player player = Minecraft.getInstance().player;
		poseStack.mulPose(left ? leftSway : rightSway);
		if (player != null) {
			poseStack.mulPose(motion.draw(hand, left, shown, player.getItemInHand(hand), ticks));
		}
	}

	/** Le bouclier monte avec le bras, et recule sous le choc. */
	public void shield(PoseStack poseStack, HumanoidArm arm) {
		float side = arm == HumanoidArm.LEFT ? -1 : 1;
		float low = 1 - raised;
		poseStack.mulPose(HandMotion.around(side, side * 0.12F * low, -0.42F * low - 0.05F * shock, 0.2F * shock, 14 * shock - 18 * low, side * 25 * low, side * 6 * shock));
	}

	/**
	 * Dessine la main qui agit, ce qu'elle tient, et l'autre main si elle l'aide.
	 *
	 * @return faux si le jeu doit le faire lui-même
	 */
	public boolean submit(AvatarRenderState avatar, HumanoidArm arm, ItemStack item, boolean otherEmpty, ItemStackRenderState model, PoseStack poseStack,
		SubmitNodeCollector collector, int light) {
		ViewShape shape = item.isEmpty() ? null : ViewShape.of(item, avatar.isUsingItem && avatar.useItemHand.asArm(avatar.mainArm) == arm);
		if (!drives(arm) || shape == null && !item.isEmpty()) {
			return false;
		}
		boolean left = arm == HumanoidArm.LEFT;
		Matrix4d[] body = frame.body().place();
		CrossbowView bolt = shape == ViewShape.CROSSBOW ? crossbow : null;
		Arm shown;
		if (shape == null) {
			shown = bareArm(left).towards(arm(body, arm), weight);
		} else {
			Grip view = shape.view(left);
			Vector3d usual = new Vector3d(left ? -USUAL.x : USUAL.x, USUAL.y, USUAL.z).add(view.point());
			Hold wanted = held(frame, angle, body, arm, shape.body(left));
			if (bolt != null) {
				wanted = wanted.towards(bolt.hold(), bolt.share());
			}
			Hold resting = new Hold(usual, view.direction(), view.edge());
			Hold now = resting.towards(wanted, weight);
			if (shape == ViewShape.FLAT) {
				Hold turned = resting.towards(wanted, FLAT_TURN * weight);
				now = new Hold(now.point(), turned.direction(), turned.edge());
			}
			Matrix3d turn = new Grip(now.point(), now.direction(), now.edge()).axes().mul(view.axes().transpose());
			Matrix4d place = new Matrix4d().translation(now.point()).mul(new Matrix4d(turn)).translate(-view.point().x, -view.point().y, -view.point().z);
			poseStack.pushPose();
			poseStack.mulPose(new Matrix4f(place));
			model.submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, 0);
			poseStack.popPose();
			SwingTrail trail = trail(item, arm, shape, resting);
			if (trail != null) {
				trail.submit(poseStack, collector);
			}
			shown = reaching(now.point(), left);
			if (bolt != null) {
				// La main est sous la poignée ; elle vient du bas de l'écran.
				shown = shown.towards(hidden(left).towards(reaching(bolt.under(), left), weight), bolt.share());
			}
		}
		if (!avatar.isInvisible) {
			draw(avatar, arm, shown, poseStack, collector, light);
			if (frame.otherHand() != OtherHand.LOOSE && otherEmpty) {
				HumanoidArm other = arm.getOpposite();
				Arm helping = arm(body, other);
				if (bolt != null) {
					helping = helping.towards(reaching(bolt.other(), !left), bolt.share());
				}
				draw(avatar, other, hidden(!left).towards(helping, weight), poseStack, collector, light);
			}
		}
		return true;
	}

	private @Nullable SwingTrail trail(ItemStack item, HumanoidArm arm, ViewShape shape, Hold resting) {
		SwingTrail.Edge edge = recent.isEmpty() ? null : SwingTrail.Edge.of(item);
		if (edge == null) {
			return null;
		}
		List<Hold> holds = new ArrayList<>();
		for (PlayerActions.Moment moment : recent) {
			holds.add(resting.towards(held(moment.frame(), moment.angle(), moment.frame().body().place(), arm, shape.body(arm == HumanoidArm.LEFT)), weight));
		}
		return edge.trail(holds, ITEM_PIXEL, 1);
	}

	private static double side(HumanoidArm arm) {
		return arm == HumanoidArm.LEFT ? -1 : 1;
	}

	private static Vector3d seen(ViewAngle angle, double side, Vector3d point) {
		double height = -(point.y + EYES) * PIXEL;
		if (height < LOW) {
			height = LOW + LOW_SHARE * (height - LOW);
		} else if (height > HIGH) {
			height = HIGH + HIGH_SHARE * (height - HIGH);
		}
		return angle.place(new Vector3d(-point.x * PIXEL, height, Math.min(-NEAREST, DEPTH * point.z * PIXEL - AHEAD)), side);
	}

	private static Vector3d facing(ViewAngle angle, double side, Vector3d direction) {
		return angle.direction(new Vector3d(-direction.x, -direction.y, direction.z), side);
	}

	/** Où le geste tient l'objet. */
	private static Hold held(GestureFrame frame, ViewAngle angle, Matrix4d[] body, HumanoidArm arm, Grip grip) {
		Matrix4d elbow = new Matrix4d(body[GestureFrame.elbow(arm).ordinal()]);
		Matrix4d shift = arm == HumanoidArm.LEFT ? frame.left() : frame.right();
		if (shift != null) {
			elbow.mul(shift);
		}
		double side = side(frame.acting());
		return new Hold(seen(angle, side, elbow.transformPosition(new Vector3d(grip.point()))), facing(angle, side, elbow.transformDirection(new Vector3d(grip.direction()))),
			facing(angle, side, elbow.transformDirection(new Vector3d(grip.edge()))));
	}

	private Arm arm(Matrix4d[] body, HumanoidArm arm) {
		Matrix4d elbow = body[GestureFrame.elbow(arm).ordinal()];
		return reaching(seen(angle, side(frame.acting()), elbow.transformPosition(new Vector3d(0, PlayerPose.FOREARM, 0))), arm == HumanoidArm.LEFT);
	}

	/** Un bras hors de l'écran, en bas. */
	private static Arm hidden(boolean left) {
		return reaching(new Vector3d(left ? -0.55 : 0.55, -1.05, -0.6), left);
	}

	/** Un bras tendu vers ce point depuis le bas de l'écran. */
	private static Arm reaching(Vector3d hand, boolean left) {
		Vector3d along = new Vector3d(left ? -SHOULDER.x : SHOULDER.x, SHOULDER.y, SHOULDER.z).sub(hand).negate();
		double stretch = Math.max(1, along.length() / LONGEST_ARM);
		along.normalize();
		Vector3d across = new Vector3d(-1, 0, 0).fma(along.x, along).normalize();
		return new Arm(hand, new Quaterniond().setFromNormalized(new Matrix3d(across, along, new Vector3d(across).cross(along))), stretch);
	}

	/** Le bras nu, là où le jeu le montre. */
	private static Arm bareArm(boolean left) {
		float side = left ? -1 : 1;
		Matrix4d place = new Matrix4d().translate(side * 0.64, -0.6, -0.72).rotateY(side * 45 * Mth.DEG_TO_RAD).translate(-side, 3.6, 3.5)
			.rotateZ(side * 120 * Mth.DEG_TO_RAD).rotateX(200 * Mth.DEG_TO_RAD).rotateY(-side * 135 * Mth.DEG_TO_RAD).translate(side * 5.6, 0, 0)
			.translate(-side * 5 * PIXEL, 2 * PIXEL, 0).rotateZ(side * 0.1);
		return new Arm(place.transformPosition(new Vector3d(-side * PIXEL, HAND * PIXEL, 0)), place.getNormalizedRotation(new Quaterniond()), 1);
	}

	private static void draw(AvatarRenderState avatar, HumanoidArm arm, Arm shown, PoseStack poseStack, SubmitNodeCollector collector, int light) {
		AvatarRenderer<?> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(avatar);
		boolean left = arm == HumanoidArm.LEFT;
		ModelPart part = left ? renderer.getModel().leftArm : renderer.getModel().rightArm;
		PartPose rest = part.getInitialPose();
		Matrix4d place = new Matrix4d().translationRotate(shown.hand, shown.turn).scale(1, shown.stretch, 1).translate(left ? -PIXEL : PIXEL, -HAND * PIXEL, 0)
			.rotateZ(left ? 0.1 : -0.1).translate(-rest.x() * PIXEL, -rest.y() * PIXEL, -rest.z() * PIXEL);
		Identifier skin = avatar.skin.body().texturePath();
		poseStack.pushPose();
		poseStack.mulPose(new Matrix4f(place));
		if (left) {
			renderer.renderLeftHand(poseStack, collector, light, skin, avatar.showLeftSleeve);
		} else {
			renderer.renderRightHand(poseStack, collector, light, skin, avatar.showRightSleeve);
		}
		poseStack.popPose();
	}
}
