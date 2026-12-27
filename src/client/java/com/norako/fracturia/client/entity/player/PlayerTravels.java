package com.norako.fracturia.client.entity.player;

import static com.norako.fracturia.client.entity.player.Curve.key;
import static com.norako.fracturia.client.entity.player.Curve.smooth;
import static com.norako.fracturia.client.entity.player.Curve.wave;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import org.joml.Matrix4d;
import org.joml.Vector3d;

/**
 * Se déplacer autrement qu'à pied : nager, ramper, grimper, planer, monter une bête ou ramer. Quand il nage ou qu'il plane, le jeu
 * couche déjà tout son corps : ici il reste droit, et va vers le haut du modèle.
 */
final class PlayerTravels {
	/** Le modèle du joueur est un peu réduit : 1 bloc en vaut autant de pixels. */
	private static final double BLOCK = 16 / 0.9375;

	/** Bras du crawl, sur un cycle : avant, écart, coude. Il entre dans l'eau, tire, pousse, puis repasse au-dessus de l'eau. */
	private static final Curve CRAWL_ARM = Curve.of(key(0, 172, 6, 12), key(0.12, 170, 5, 6), key(0.35, 105, 14, 55), key(0.55, 18, 8, 22), key(0.66, -20, 16, 60),
		key(0.8, -95, 34, 95), key(0.92, -160, 18, 45), key(1, -188, 6, 12));
	/** La brasse, sous l'eau. Bras : avant, écart, coude ; jambes : avant, écart, genou. */
	private static final Curve BREAST_ARM = Curve.of(key(0, 172, 4, 4), key(0.22, 172, 6, 4), key(0.42, 150, 52, 12), key(0.57, 98, 58, 60), key(0.7, 72, 12, 115), key(0.84, 130, 4, 72),
		key(1, 172, 4, 4));
	private static final Curve BREAST_LEG = Curve.of(key(0, -5, 2, 4), key(0.45, -5, 3, 9), key(0.68, 52, 14, 108), key(0.8, 40, 36, 72), key(0.92, -4, 20, 10), key(1, -5, 2, 4));

	private PlayerTravels() {
	}

	private static double turnOf(double cycle, double shift) {
		double u = cycle + shift;
		return u - Math.floor(u);
	}

	private static double sway(double cycle, double shift) {
		return Math.sin(2 * Math.PI * (cycle - shift));
	}

	/** En surface, il nage le crawl. */
	static PlayerPose crawlStroke(double cycle) {
		double roll = sway(cycle, 0.02);
		PlayerPose pose = new PlayerPose()
			.turn(PlayerJoint.HIPS, 0, 16 * roll, 0)
			.turn(PlayerJoint.CHEST, -7, 18 * sway(cycle, -0.02), 3 * sway(cycle, 0.25))
			.aimHead(-56, 10 * roll, 0);
		for (int side = 0; side < 2; side++) {
			boolean left = side == 0;
			double[] arm = CRAWL_ARM.at(turnOf(cycle, left ? 0 : 0.5));
			double kick = Math.sin(6 * Math.PI * cycle + (left ? 0 : Math.PI));
			double late = Math.sin(6 * Math.PI * cycle + (left ? 0 : Math.PI) - 1.1);
			pose.arm(left, arm[0], arm[1], arm[2], 0).leg(left, 3 + 17 * kick, 3, 15 - 12 * late);
		}
		return pose;
	}

	/** Sous l'eau, une brasse : il s'étire, tire, ramène, puis pousse des jambes. */
	static PlayerPose breastStroke(double cycle) {
		double u = turnOf(cycle, 0);
		double[] arm = BREAST_ARM.at(u);
		double[] leg = BREAST_LEG.at(u);
		double pull = smooth(u, 0.35, 0.65) * (1 - smooth(u, 0.75, 1));
		double ripple = sway(cycle, 0.1);
		return new PlayerPose().moveHips(0, 0, 0.9 * ripple)
			.turn(PlayerJoint.HIPS, 5 * ripple, 0, 0)
			.turn(PlayerJoint.CHEST, -4 - 13 * pull - 4 * sway(cycle, 0.25), 0, 0)
			.aimHead(-48 - 14 * pull, 0, 0)
			.arm(true, arm[0], arm[1], arm[2], 0).arm(false, arm[0], arm[1], arm[2], 0)
			.leg(true, leg[0], leg[1], leg[2]).leg(false, leg[0], leg[1], leg[2]);
	}

	/** Au sol dans un passage bas, il rampe sur les coudes. */
	static PlayerPose crawl(double cycle) {
		double roll = sway(cycle, 0);
		PlayerPose pose = new PlayerPose().moveHips(1.1 * roll, 0, 0)
			.turn(PlayerJoint.HIPS, 0, 7 * roll, 7 * roll)
			.turn(PlayerJoint.CHEST, -13, -6 * roll, -13 * roll)
			.aimHead(-62, 0, -3 * roll);
		for (int side = 0; side < 2; side++) {
			boolean left = side == 0;
			double way = left ? 1 : -1;
			double push = way * roll;
			double late = way * sway(cycle, 0.12);
			pose.arm(left, 126 + 40 * push, 24 - 6 * push, 74 - 42 * push, 14).leg(left, 16 - 26 * late, 16 - 12 * late, 40 - 36 * late);
		}
		return pose;
	}

	/** Il se tient à la surface : ses mains godillent et ses jambes pédalent. @param pace de 0 sur place à 1 quand il avance */
	static PlayerPose tread(double time, double pace) {
		double w = time * 2 * Math.PI / 1.5;
		PlayerPose pose = new PlayerPose().moveHips(0.5 * Math.sin(w * 0.5), 0.8 * Math.sin(w), 0)
			.turn(PlayerJoint.HIPS, 9 + 24 * pace + 2 * Math.sin(w), 0, 2 * Math.sin(w * 0.5))
			.turn(PlayerJoint.CHEST, 5 + 5 * pace - 2 * Math.sin(w), 0, -3 * Math.sin(w * 0.5))
			.aimHead(-3, 0, 0);
		for (int side = 0; side < 2; side++) {
			boolean left = side == 0;
			double shift = left ? 0 : 0.5;
			double legs = w * (1 + 0.35 * pace) + (left ? 0 : Math.PI);
			pose.arm(left, 52 + 26 * pace + (11 + 14 * pace) * Math.cos(w + shift), 42 + 21 * Math.sin(w + shift), 34 + 14 * Math.cos(w + shift + 0.9), 18 * Math.cos(w + shift));
			pose.leg(left, 26 - 14 * pace + 25 * Math.sin(legs), 7, 50 - 12 * pace + 32 * Math.sin(legs - 1.3));
		}
		return pose;
	}

	/** Sur une échelle, une main puis l'autre ; un cycle vaut deux barreaux par main. */
	static PlayerPose climb(double cycle) {
		double side = Math.cos(2 * Math.PI * (cycle - 0.02));
		PlayerPose pose = new PlayerPose().moveHips(0.7 * side, -1 - 0.35 * Math.cos(4 * Math.PI * cycle), 0.9)
			.turn(PlayerJoint.HIPS, 6, 0, 5 * side)
			.turn(PlayerJoint.CHEST, 2, -7 * side, -8 * side)
			.aimHead(-8, 0, 0);
		for (int i = 0; i < 2; i++) {
			boolean left = i == 0;
			int out = left ? 1 : -1;
			double hand = turnOf(cycle, left ? 0 : 0.5);
			double foot = turnOf(cycle, left ? 0.5 : 0);
			double held = Math.min(1, hand / 0.55);
			double back = smooth(hand, 0.55, 1);
			double lifted = Math.sin(Math.PI * back);
			pose.reach(left, new Vector3d(out * (3.4 + 0.8 * lifted), -30.6 + 13 * (hand < 0.55 ? held : 1 - back), -5.2 + 2.6 * lifted), new Vector3d(0.9, 0.7, 0.35));
			double stood = Math.min(1, foot / 0.55);
			double step = smooth(foot, 0.55, 1);
			pose.foot(left, 2.3, -2.6 + 1.9 * Math.sin(Math.PI * step), 10 * (foot < 0.55 ? 1 - stood : step), 12, 0.4);
		}
		return pose;
	}

	/** Arrêté sur une échelle : il se penche en arrière au bout d'un bras, et souffle. */
	static PlayerPose hang(double time) {
		double breath = wave(time, 2.8);
		double lean = wave(time, 5.6);
		PlayerPose pose = new PlayerPose().moveHips(-0.6 + 0.3 * lean, -0.4, 1.9 + 0.3 * breath)
			.turn(PlayerJoint.HIPS, -4, 12 + 3 * lean, -3)
			.turn(PlayerJoint.CHEST, -7 + 1.6 * breath, 14 + 3 * lean, -3)
			.aimHead(2, 0, 0)
			.foot(true, 2.3, -2.6, 4.2, 14, 0.4)
			.foot(false, 2.2, -2.6, 0, 16, 0.4);
		pose.reach(false, new Vector3d(-3.4, -26.5, -5.2), new Vector3d(0.7, 0.9, 0.2));
		return pose.arm(true, 4 + 5 * lean, 13 + 2 * breath, 20 + 3 * breath, 0);
	}

	/** Il se laisse glisser le long des montants. */
	static PlayerPose slide(double time) {
		double shake = Math.sin(time * 41) * 0.12 + Math.sin(time * 27) * 0.1;
		PlayerPose pose = new PlayerPose().moveHips(shake, 1.4, 2.1)
			.turn(PlayerJoint.HIPS, -9, 0, 1.5 * wave(time, 1.1))
			.turn(PlayerJoint.CHEST, 7, 0, -2 * wave(time, 1.1))
			.aimHead(17, 0, 0)
			.foot(true, 4.6, -3.2, 1.6 + shake, 34, 0.4)
			.foot(false, 4.6, -3.2, 0.4 - shake, 34, 0.4);
		pose.reach(true, new Vector3d(5.6, -23.4 + shake, -5), new Vector3d(1, 0.5, 0.3));
		pose.reach(false, new Vector3d(-5.6, -25.2 - shake, -5), new Vector3d(1, 0.5, 0.3));
		return pose;
	}

	/**
	 * Avec ses élytres.
	 *
	 * @param pitch vers où il pique, en degrés ; négatif, il remonte
	 * @param bank  à quel point il s'incline dans un virage, en degrés
	 * @param boost de 0 à 1 : une fusée le pousse
	 */
	static PlayerPose glide(double time, double pitch, double bank, double boost) {
		double dive = Math.max(smooth(pitch, 12, 55), boost);
		double rise = smooth(-pitch, 8, 50) * (1 - boost);
		double calm = 1 - Math.max(dive, rise);
		double slow = wave(time, 3.1);
		double quick = Math.sin(time * 23) * (0.6 + 1.5 * dive);
		PlayerPose pose = new PlayerPose().moveHips(0, 0, 0.5 * slow * calm)
			.turn(PlayerJoint.HIPS, 3 * slow * calm + 10 * rise, bank, 0)
			.turn(PlayerJoint.CHEST, -10 + 6 * dive - 8 * rise - 2 * slow * calm, 0.15 * bank, -0.22 * bank)
			.aimHead(-50 + 8 * dive + 22 * rise, 0, 0);
		for (int side = 0; side < 2; side++) {
			boolean left = side == 0;
			int way = left ? 1 : -1;
			double inside = way * bank / 40;
			pose.arm(left, -14 * calm - 16 * dive + 34 * rise + 4 * wave(time + 0.4 * side, 2.3) * calm, 44 * calm + 9 * dive + 68 * rise + 16 * inside * calm + quick, 16 * calm + 4 * dive + 26 * rise, 0);
			double legs = wave(time + (left ? 0 : 0.9), 1.9);
			pose.leg(left, -5 + 5 * legs * calm + 34 * rise + quick, 4 + 3 * rise, 10 + 5 * legs * calm + 34 * rise - 7 * dive);
		}
		return pose;
	}

	/** Emporté par Impulsion, il se tend derrière son trident comme une flèche. */
	static PlayerPose spin() {
		return new PlayerPose()
			.turn(PlayerJoint.CHEST, -5, 0, 0)
			.aimHead(-30, 0, 0)
			.arm(true, 170, -3, 14, 0).arm(false, 176, -3, 6, 0)
			.leg(true, 5, -2, 6).leg(false, -7, -2, 12);
	}

	/**
	 * À cheval, ou sur toute autre bête : les rênes en main, il suit la foulée.
	 *
	 * @param gallop de 0 au pas à 1 au galop
	 * @param jump   vitesse verticale de la bête, en blocs par tick
	 */
	static PlayerPose ride(double time, double cycle, double pace, double gallop, double jump) {
		double bounce = pace * Math.cos(2 * Math.PI * cycle);
		double late = pace * Math.cos(2 * Math.PI * (cycle - 0.14));
		double up = Math.clamp(jump * 2.2, -0.8, 1);
		double breath = wave(time, 3) * (1 - pace);
		double stand = gallop * 2 + Math.max(0, up) * 2;
		double lean = 3 + 21 * gallop + 16 * up;
		PlayerPose pose = new PlayerPose().moveHips(0.5 * pace * (1 - gallop) * Math.sin(Math.PI * cycle), -stand - (0.6 + 0.9 * gallop) * bounce, -0.5 * gallop)
			.turn(PlayerJoint.HIPS, 0.5 * lean + 3 * late, 0, 1.5 * pace * (1 - gallop) * Math.sin(Math.PI * cycle))
			.turn(PlayerJoint.CHEST, 0.5 * lean - 5 * late + 1.5 * breath, 0, 0)
			.aimHead(-1.5 * late, 0, 0);
		for (int side = 0; side < 2; side++) {
			boolean left = side == 0;
			int way = left ? 1 : -1;
			// Les pieds restent dans les étriers quand il se soulève.
			pose.turn(left ? PlayerJoint.LEFT_LEG : PlayerJoint.RIGHT_LEG, -72 + 5 * stand - 3 * bounce, -way * 27, 0);
			pose.turn(left ? PlayerJoint.LEFT_SHIN : PlayerJoint.RIGHT_SHIN, 82 - 9 * stand + 4 * bounce, 0, 0);
			pose.reach(left, new Vector3d(way * 1.7, -16.4 - 0.6 * stand - 0.5 * late, -7.6 - 1.6 * gallop - 1.2 * late * gallop), new Vector3d(0.8, 0.8, 0.5));
		}
		return pose;
	}

	/** Assis, les mains sur les cuisses. @param sway ce qui le secoue, de -1 à 1 */
	static PlayerPose sit(double time, double lean, double sway) {
		double breath = wave(time, 3);
		PlayerPose pose = new PlayerPose().moveHips(0, -0.15 * Math.abs(sway), 0)
			.turn(PlayerJoint.HIPS, -5 + 0.4 * lean, 0, 1.5 * sway)
			.turn(PlayerJoint.CHEST, 7 + 0.6 * lean + 1.5 * breath, 0, -3 * sway)
			.aimHead(0, 0, 0);
		for (int side = 0; side < 2; side++) {
			boolean left = side == 0;
			int way = left ? 1 : -1;
			pose.turn(left ? PlayerJoint.LEFT_LEG : PlayerJoint.RIGHT_LEG, -88, -way * 13, 0);
			pose.turn(left ? PlayerJoint.LEFT_SHIN : PlayerJoint.RIGHT_SHIN, 56, 0, 0);
			pose.reach(left, new Vector3d(way * 4.1, -14.6, -5.6), new Vector3d(1, 0.5, 0.5));
		}
		return pose;
	}

	/** Il rame : ses mains ne lâchent pas les pagaies que le jeu fait bouger, et tout son dos tire. */
	static PlayerPose row(Player player, AbstractBoat boat, float partialTicks) {
		Vector3d[] hands = new Vector3d[2];
		double pull = 0;
		double yaw = Math.toRadians(boat.getYRot(partialTicks));
		double feet = Mth.lerp(partialTicks, player.yo, player.getY()) - Mth.lerp(partialTicks, boat.yo, boat.getY());
		double ahead = -Math.sin(yaw) * (player.getX() - boat.getX()) + Math.cos(yaw) * (player.getZ() - boat.getZ());
		for (int side = 0; side < 2; side++) {
			double time = boat.getRowingTime(side, partialTicks);
			// Les angles que le jeu donne aux pagaies.
			double dip = Mth.lerp((Math.sin(-time) + 1) / 2, -Math.PI / 3, -Math.PI / 12);
			double sweep = Mth.lerp((Math.sin(1 - time) + 1) / 2, -Math.PI / 4, Math.PI / 4);
			Vector3d handle = new Matrix4d().translate(3, -5, side == 0 ? 9 : -9).rotateZ(Math.PI / 16).rotateY(side == 0 ? sweep : Math.PI - sweep).rotateX(dip)
				.transformPosition(new Vector3d(0, 1, -4));
			hands[side] = new Vector3d(handle.z / 16, -(0.375 - handle.y / 16 - feet), ahead - handle.x / 16).mul(BLOCK);
			pull += 0.5 * Math.clamp((hands[side].z + 5.5) / 3, -1, 1);
		}
		PlayerPose pose = new PlayerPose()
			.turn(PlayerJoint.HIPS, -4 - 6 * pull, 0, 0)
			.turn(PlayerJoint.CHEST, 9 - 11 * pull, 0, 0)
			.aimHead(1 - 2 * pull, 0, 0);
		for (int side = 0; side < 2; side++) {
			boolean left = side == 0;
			pose.turn(left ? PlayerJoint.LEFT_LEG : PlayerJoint.RIGHT_LEG, -86, left ? -9 : 9, 0);
			pose.turn(left ? PlayerJoint.LEFT_SHIN : PlayerJoint.RIGHT_SHIN, 30 - 6 * pull, 0, 0);
			pose.reach(left, hands[side], new Vector3d(0.9, 0.7, 0.6));
		}
		return pose;
	}
}
