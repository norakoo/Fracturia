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
 * Ses mains vues par ses yeux. Avec un objet, elles ont leurs propres gestes, faits pour cette vue ; à mains nues, on voit les
 * bras faire ceux que les autres joueurs voient. À l'écran : x à droite, y en haut, z vers lui.
 *
 * @param frame  le geste en cours, ou null
 * @param weight de 0 à 1 : à quel point le geste est là
 * @param view   ce qu'il tient pendant ce geste, ou null s'il se bat à mains nues
 * @param recent où en était son coup juste avant, pour la traînée de son arme
 * @param raised de 0 à 1 : son bouclier est levé
 * @param shock  de 0 à 1 : son bouclier encaisse
 */
public record FirstPersonHands(@Nullable GestureFrame frame, double weight, @Nullable ItemView view, List<ItemView> recent, HandMotion motion, Matrix4f rightSway,
	Matrix4f leftSway, double ticks, float raised, float shock) {
	public static final RenderStateDataKey<FirstPersonHands> KEY = RenderStateDataKey.create(() -> "fracturia:first_person_hands");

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
	/** De la main qui tient un objet à son épaule. */
	private static final Vector3d BELOW = new Vector3d(0.24, -1, 0.3);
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

	/** Le bras entier : son épaule droite, vers où son coude s'écarte, la longueur de chaque moitié, et sa grosseur à l'écran. */
	private static final Vector3d REAL_SHOULDER = new Vector3d(0.5, -0.72, 0.12);
	private static final Vector3d ELBOW_SIDE = new Vector3d(0.7, -1, 0.1);
	/** De même pour l'autre bras quand il aide : il vient de l'autre côté de l'écran. */
	private static final Vector3d HELPING_SHOULDER = new Vector3d(0.5, -0.7, 0);
	private static final Vector3d HELPING_ELBOW = new Vector3d(0.7, -1, 0.1);
	private static final double HALF_ARM = 0.62;
	private static final double THICKNESS = 0.8;

	/** Un bras à l'écran : sa main, comment il est tourné, de combien il s'allonge, et sa grosseur. */
	private record Arm(Vector3d hand, Quaterniond turn, double stretch, double size) {
		Arm towards(Arm to, double amount) {
			return new Arm(hand.lerp(to.hand, amount, new Vector3d()), turn.slerp(to.turn, amount, new Quaterniond()), stretch + (to.stretch - stretch) * amount,
				size + (to.size - size) * amount);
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
			if (emptied(arm)) {
				motion.emptied(hand);
			} else {
				poseStack.mulPose(motion.draw(hand, left, shown, player.getItemInHand(hand), ticks));
			}
		}
	}

	/** Il vient de lancer ou de poser ce qu'il tenait : sa main vide finit son geste, sans attendre que le jeu range l'objet. */
	private boolean emptied(HumanoidArm arm) {
		Player player = Minecraft.getInstance().player;
		return drives(arm) && player != null && player.getItemInHand(arm == player.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND).isEmpty();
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
	public boolean submit(AvatarRenderState avatar, HumanoidArm arm, ItemStack shown, boolean otherEmpty, ItemStackRenderState model, PoseStack poseStack,
		SubmitNodeCollector collector, int light) {
		ItemStack item = emptied(arm) ? ItemStack.EMPTY : shown;
		boolean using = avatar.isUsingItem && avatar.useItemHand.asArm(avatar.mainArm) == arm;
		ViewShape shape = item.isEmpty() ? null : ViewShape.of(item, using);
		boolean left = arm == HumanoidArm.LEFT;
		boolean acts = drives(arm);
		// Manger, boire, brosser, charger à la lance, tourner avec Impulsion : le jeu s'en occupe.
		boolean shooting = shape == ViewShape.BOW || shape == ViewShape.CROSSBOW || shape == ViewShape.TRIDENT_THROWING;
		if (!acts && (shape == null || using && !shooting || avatar.isAutoSpinAttack) || shape == null && !item.isEmpty()) {
			return false;
		}
		ItemView rest = shape == null ? null : WieldView.rest(shape, left);
		Matrix4d[] body = acts ? frame.body().place() : null;
		Arm acting = rest == null ? bareArm(left) : holding(rest.under(), left, rest.low());
		if (acts) {
			acting = acting.towards(view == null ? arm(body, arm) : holding(view.under(), left, view.low()), weight);
		}
		if (shape != null) {
			Hold resting = rest.hold();
			poseStack.pushPose();
			poseStack.mulPose(new Matrix4f(place(shape, resting, acts, left)));
			model.submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, 0);
			poseStack.popPose();
			SwingTrail trail = acts ? trail(item, resting) : null;
			if (trail != null) {
				trail.submit(poseStack, collector);
			}
		}
		if (!avatar.isInvisible) {
			draw(avatar, arm, acting, poseStack, collector, light);
			if (acts && frame.otherHand() != OtherHand.LOOSE && otherEmpty && (view == null || view.other() != null)) {
				HumanoidArm other = arm.getOpposite();
				Arm helping = view == null || view.other() == null ? arm(body, other)
					: view.low() == ItemView.FROM_SHOULDER ? bending(view.other(), HELPING_SHOULDER, HELPING_ELBOW, !left) : holding(view.other(), !left, view.low());
				draw(avatar, other, hidden(!left).towards(helping, weight), poseStack, collector, light);
			}
		}
		return true;
	}

	/** Un point de l'objet que tient ce bras, comme ses yeux le voient en ce moment. @param point depuis la place que le jeu donne à l'objet */
	Vector3d seen(ViewShape shape, HumanoidArm arm, Vector3d point) {
		boolean left = arm == HumanoidArm.LEFT;
		place(shape, WieldView.rest(shape, left).hold(), drives(arm), left).transformPosition(point);
		return new Matrix4d(left ? leftSway : rightSway).transformPosition(point);
	}

	/** Où dessiner l'objet, depuis la place que le jeu lui donne. */
	private Matrix4d place(ViewShape shape, Hold resting, boolean acts, boolean left) {
		Hold now = !acts || view == null ? resting : resting.towards(view.hold(), weight);
		if (shape == ViewShape.FLAT && acts && view != null) {
			Hold turned = resting.towards(view.hold(), FLAT_TURN * weight);
			now = new Hold(now.point(), turned.direction(), turned.edge());
		}
		Grip grip = shape.view(left);
		Matrix3d turn = new Grip(now.point(), now.direction(), now.edge()).axes().mul(grip.axes().transpose());
		return new Matrix4d().translation(now.point()).mul(new Matrix4d(turn)).translate(-grip.point().x, -grip.point().y, -grip.point().z);
	}

	private @Nullable SwingTrail trail(ItemStack item, Hold resting) {
		SwingTrail.Edge edge = recent.isEmpty() ? null : SwingTrail.Edge.of(item);
		if (edge == null) {
			return null;
		}
		List<Hold> holds = new ArrayList<>();
		for (ItemView before : recent) {
			holds.add(resting.towards(before.hold(), weight));
		}
		return edge.trail(holds, ITEM_PIXEL, 1);
	}

	private static Vector3d seen(Vector3d point) {
		double height = -(point.y + EYES) * PIXEL;
		if (height < LOW) {
			height = LOW + LOW_SHARE * (height - LOW);
		} else if (height > HIGH) {
			height = HIGH + HIGH_SHARE * (height - HIGH);
		}
		return new Vector3d(-point.x * PIXEL, height, Math.min(-NEAREST, DEPTH * point.z * PIXEL - AHEAD));
	}

	private Arm arm(Matrix4d[] body, HumanoidArm arm) {
		Matrix4d elbow = body[GestureFrame.elbow(arm).ordinal()];
		return reaching(seen(elbow.transformPosition(new Vector3d(0, PlayerPose.FOREARM, 0))), arm == HumanoidArm.LEFT);
	}

	/** Un bras hors de l'écran, en bas. */
	private static Arm hidden(boolean left) {
		return reaching(new Vector3d(left ? -0.55 : 0.55, -1.05, -0.6), left);
	}

	/** Un bras tendu vers ce point depuis le coin de l'écran. */
	private static Arm reaching(Vector3d hand, boolean left) {
		return reaching(hand, new Vector3d(left ? -SHOULDER.x : SHOULDER.x, SHOULDER.y, SHOULDER.z));
	}

	/** Une main qui tient un objet. @param low de 0 à 1 : son bras vient d'en dessous, pour ne pas le cacher */
	private static Arm holding(Vector3d hand, boolean left, double low) {
		if (low == ItemView.FROM_SHOULDER) {
			return bending(hand, REAL_SHOULDER, ELBOW_SIDE, left);
		}
		Vector3d corner = new Vector3d(left ? -SHOULDER.x : SHOULDER.x, SHOULDER.y, SHOULDER.z);
		return reaching(hand, corner.lerp(new Vector3d(left ? -BELOW.x : BELOW.x, BELOW.y, BELOW.z).add(hand), low));
	}

	/** L'avant-bras d'un bras qui part de l'épaule et plie au coude. */
	private static Arm bending(Vector3d hand, Vector3d from, Vector3d side, boolean left) {
		double flip = left ? -1 : 1;
		Vector3d shoulder = new Vector3d(flip * from.x, from.y, from.z);
		Vector3d reach = new Vector3d(hand).sub(shoulder);
		double half = Math.min(reach.length() / 2, HALF_ARM);
		reach.normalize();
		Vector3d out = new Vector3d(flip * side.x, side.y, side.z);
		out.fma(-out.dot(reach), reach).normalize();
		Vector3d elbow = shoulder.fma(half, reach).fma(Math.sqrt(HALF_ARM * HALF_ARM - half * half), out);
		Arm arm = reaching(hand, elbow);
		return new Arm(arm.hand, arm.turn, 1.25, THICKNESS);
	}

	private static Arm reaching(Vector3d hand, Vector3d from) {
		Vector3d along = new Vector3d(hand).sub(from);
		double stretch = Math.max(1, along.length() / LONGEST_ARM);
		along.normalize();
		Vector3d across = new Vector3d(-1, 0, 0).fma(along.x, along).normalize();
		return new Arm(hand, new Quaterniond().setFromNormalized(new Matrix3d(across, along, new Vector3d(across).cross(along))), stretch, 1);
	}

	/** Le bras nu, là où le jeu le montre. */
	private static Arm bareArm(boolean left) {
		float side = left ? -1 : 1;
		Matrix4d place = new Matrix4d().translate(side * 0.64, -0.6, -0.72).rotateY(side * 45 * Mth.DEG_TO_RAD).translate(-side, 3.6, 3.5)
			.rotateZ(side * 120 * Mth.DEG_TO_RAD).rotateX(200 * Mth.DEG_TO_RAD).rotateY(-side * 135 * Mth.DEG_TO_RAD).translate(side * 5.6, 0, 0)
			.translate(-side * 5 * PIXEL, 2 * PIXEL, 0).rotateZ(side * 0.1);
		return new Arm(place.transformPosition(new Vector3d(-side * PIXEL, HAND * PIXEL, 0)), place.getNormalizedRotation(new Quaterniond()), 1, 1);
	}

	private static void draw(AvatarRenderState avatar, HumanoidArm arm, Arm shown, PoseStack poseStack, SubmitNodeCollector collector, int light) {
		AvatarRenderer<?> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(avatar);
		boolean left = arm == HumanoidArm.LEFT;
		ModelPart part = left ? renderer.getModel().leftArm : renderer.getModel().rightArm;
		PartPose rest = part.getInitialPose();
		Matrix4d place = new Matrix4d().translationRotate(shown.hand, shown.turn).scale(shown.size, shown.size * shown.stretch, shown.size).translate(left ? -PIXEL : PIXEL, -HAND * PIXEL, 0)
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
