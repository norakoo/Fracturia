package com.norako.fracturia.client.entity.player;

import com.norako.fracturia.client.entity.player.Strikes.OtherHand;
import com.norako.fracturia.client.entity.player.Strikes.Strike;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.SpyglassItem;
import net.minecraft.world.item.TridentItem;
import org.joml.Matrix4d;
import org.jspecify.annotations.Nullable;

/** Choisit le geste d'un joueur d'après ce qu'il fait de ses mains, et enchaîne les gestes. Ne change rien au jeu lui-même. */
final class PlayerActions {
	private static final double TICK = 0.05;
	/** Vitesse des coups, et temps entre le clic et l'impact, en secondes. */
	private static final double STRIKE_SPEED = 1.2;
	private static final double WINDUP = 0.2;
	/** Après l'impact, un nouveau clic peut déjà relancer un coup. */
	private static final double RECOVERY = 0.12;
	/** Des coups aussi rapprochés, en ticks, forment un travail continu : chacun va jusqu'au bout. */
	private static final int STEADY = 7;
	/** Chez les autres joueurs, autant de coups réguliers à la suite veulent dire qu'ils cassent un bloc. */
	private static final int WORKING_SWINGS = 3;
	/** Un tir ou un lancer se voit au moins pendant ces ticks avant le geste suivant. */
	private static final int RELEASE_TICKS = 5;
	/** Le jeu ne lance un trident qu'après l'avoir tenu autant de ticks. */
	private static final int TRIDENT_READY = 10;
	/** Le trident lancé peut revenir pendant ces ticks, et de si loin, en blocs. */
	private static final int TRIDENT_AWAY = 600;
	private static final double TRIDENT_RANGE = 128;
	/** Hauteur de chute, en blocs, à partir de laquelle il lève la masse. */
	private static final double SMASH_FALL = 1.5;

	/** Ce qu'il fait tant que cela dure. */
	private enum Hold {
		NONE, BOW, WIND, AIM, BLOCK, TRIDENT, RECALL, CHARGE, BRUSH, LOOK, HORN, FISH, RAISE, EAT, DRINK
	}

	/** Un geste en train d'être joué. */
	private static final class Play {
		private final Gesture gesture;
		private final InteractionHand hand;
		private final HumanoidArm arm;
		private final boolean mirrored;
		private final double aim;
		private final OtherHand otherHand;
		private final double start;
		private final Smooth time = new Smooth();
		/** Le coup en cours, ou null si le geste dure. */
		private @Nullable Strike strike;
		private @Nullable Strikes strikes;

		Play(Gesture gesture, Player player, InteractionHand hand, double aim, OtherHand otherHand, double start) {
			this.gesture = gesture;
			this.hand = hand;
			this.arm = hand.asArm(player.getMainArm());
			// Les gestes sont écrits pour un droitier, qui tient son bouclier à gauche.
			this.mirrored = (arm == HumanoidArm.LEFT) != (gesture == WeaponGestures.SHIELD);
			this.aim = aim;
			this.otherHand = otherHand;
			this.start = start;
			time.set(start);
		}

		GestureFrame frame(Player player, double partial) {
			return frameAt(player, time.at(partial));
		}

		private GestureFrame frameAt(Player player, double instant) {
			GesturePose pose = gesture.at(instant);
			PlayerPose body = mirrored ? pose.body().mirror() : pose.body();
			boolean using = player.isUsingItem() && player.getUsedItemHand() == hand;
			HeldShape shape = HeldShape.of(player.getItemInHand(hand), using);
			Matrix4d shift = shape == null ? null : pose.shift((arm == HumanoidArm.LEFT) != mirrored, mirrored, shape);
			boolean left = arm == HumanoidArm.LEFT;
			return new GestureFrame(body, arm, left ? null : shift, left ? shift : null, aim, otherHand, gesture == HandGestures.SPYGLASS ? 1 : 0);
		}

		/** Le même geste, fait pour être vu par ses propres yeux ; null à mains nues. */
		private @Nullable ItemView view(Player player, double instant) {
			boolean left = arm == HumanoidArm.LEFT;
			if (gesture == BowGestures.BOW) {
				return ShootingView.bow(instant, left);
			}
			if (gesture == BowGestures.CROSSBOW) {
				return ShootingView.crossbow(instant, left);
			}
			ItemStack item = player.getItemInHand(hand);
			ViewShape shape = item.isEmpty() ? null : ViewShape.of(item, player.isUsingItem() && player.getUsedItemHand() == hand);
			if (shape == null && gesture == HandGestures.FISTS && strikes != null) {
				return StrikeView.fists(instant, strikes.otherHand() == OtherHand.BUSY, left);
			}
			ItemView used = UsingView.at(gesture, item, instant, left);
			if (used != null) {
				return used;
			}
			int index = strikes == null || strike == null ? 0 : strikes.all().indexOf(strike);
			ItemView wielded = strike == null || shape == null ? null : WieldView.strike(gesture, strike, index, instant, left);
			return wielded != null ? wielded : StrikeView.at(gesture, shape, strike, index, instant, left);
		}
	}

	private final Smooth weight = new Smooth();
	private final Smooth fade = new Smooth();
	private @Nullable Play play;
	private @Nullable Play previous;
	private Hold hold = Hold.NONE;
	private boolean going;
	private LivingEntity.@Nullable SwingDescription lastSwing;
	private int sinceSwing = 100;
	private int steadySwings;
	/** Ce qu'il tenait au tick d'avant, main principale puis l'autre : le dernier objet lancé ou posé a déjà quitté sa main. */
	private final ItemStack[] held = {ItemStack.EMPTY, ItemStack.EMPTY};
	private int locked;
	private int usedTicks;
	private int tridentAway;
	private boolean tridentReturning;
	private int strikeIndex = -1;
	private boolean blocked;
	/** Sens d'un va-et-vient. */
	private int way = 1;

	/** Son bouclier vient d'arrêter un coup. */
	void block() {
		blocked = true;
	}

	/** Le bras qui lance ou rappelle un trident, ou null s'il fait autre chose. */
	@Nullable HumanoidArm throwingArm() {
		return play != null && play.gesture == WeaponGestures.TRIDENT_THROW ? play.arm : null;
	}

	/** Ce bras fait un de nos gestes. */
	boolean drives(HumanoidArm arm) {
		return going && play != null && (play.arm == arm || play.otherHand != OtherHand.LOOSE);
	}

	/** Cette main tient son objet comme nous le voulons. */
	boolean holds(HumanoidArm arm) {
		return play != null && weight.now > 0 && play.arm == arm;
	}

	/** Il ne fait rien de ses mains. */
	boolean idle() {
		return weight.now == 0;
	}

	double weight(double partial) {
		return weight.at(partial);
	}

	/** @param fallen hauteur dont il est en train de tomber, en blocs */
	void tick(Player player, double fallen) {
		LivingEntity.SwingDescription swing = player.getCurrentSwing();
		boolean struck = swing != null && swing != lastSwing;
		lastSwing = swing;
		boolean steady = sinceSwing <= STEADY;
		sinceSwing = struck ? 0 : sinceSwing + 1;
		if (struck) {
			steadySwings = steady ? steadySwings + 1 : 0;
		}
		locked = Math.max(0, locked - 1);
		tridentAway = Math.max(0, tridentAway - 1);
		watchTrident(player);

		Hold wanted = wanted(player, fallen);
		if (hold != Hold.NONE && wanted != hold) {
			release(player);
		}
		if (struck && !player.isUsingItem()) {
			strike(player, swing.hand(), steady, fallen);
		}
		if (previous != null) {
			previous.time.next(previous.time.now + TICK);
		}
		if (player.isUsingItem() && wanted == Hold.NONE) {
			// Le jeu garde son propre geste.
			going = false;
		}
		if (going && hold == Hold.NONE) {
			advance(player);
		}
		if (hold != Hold.NONE) {
			hold(player);
		} else if (wanted != Hold.NONE && locked == 0 && (!going || player.isUsingItem())) {
			begin(player, wanted);
		}
		for (InteractionHand hand : InteractionHand.values()) {
			held[hand.ordinal()] = player.getItemInHand(hand).copy();
		}
		blocked = false;
		usedTicks = player.isUsingItem() ? player.getTicksUsingItem() : 0;
		weight.approach(going ? 1 : 0, going ? 0.34 : 0.2);
		fade.approach(1, 0.34);
		if (weight.now == 0) {
			play = null;
		}
		if (fade.now == 1 && fade.at(0) == 1) {
			previous = null;
		}
	}

	private Hold wanted(Player player, double fallen) {
		if (player.isUsingItem()) {
			return switch (player.getUseItem().getUseAnimation()) {
				case BOW -> Hold.BOW;
				case CROSSBOW -> Hold.WIND;
				case BLOCK -> player.getUseItem().getItem() instanceof ShieldItem ? Hold.BLOCK : Hold.NONE;
				case TRIDENT -> player.getUseItem().getItem() instanceof TridentItem ? Hold.TRIDENT : Hold.NONE;
				case SPEAR -> Hold.CHARGE;
				case BRUSH -> Hold.BRUSH;
				case SPYGLASS -> player.getUseItem().getItem() instanceof SpyglassItem ? Hold.LOOK : Hold.NONE;
				case TOOT_HORN -> Hold.HORN;
				case EAT -> Hold.EAT;
				case DRINK -> Hold.DRINK;
				default -> Hold.NONE;
			};
		}
		if (loadedCrossbow(player) != null) {
			return Hold.AIM;
		}
		if (player.fishing != null && rod(player) != null) {
			return Hold.FISH;
		}
		if (tridentReturning) {
			return Hold.RECALL;
		}
		return fallen > SMASH_FALL && player.getMainHandItem().getItem() instanceof MaceItem ? Hold.RAISE : Hold.NONE;
	}

	private static @Nullable InteractionHand loadedCrossbow(Player player) {
		for (InteractionHand hand : InteractionHand.values()) {
			ItemStack item = player.getItemInHand(hand);
			if (item.getItem() instanceof CrossbowItem && CrossbowItem.isCharged(item)) {
				return hand;
			}
		}
		return null;
	}

	private static @Nullable InteractionHand rod(Player player) {
		for (InteractionHand hand : InteractionHand.values()) {
			if (player.getItemInHand(hand).getItem() instanceof FishingRodItem) {
				return hand;
			}
		}
		return null;
	}

	/** Son trident revient-il ? S'il revient, il brille. */
	private void watchTrident(Player player) {
		List<ThrownTrident> returning = tridentAway == 0 ? List.of() : player.level().getEntitiesOfClass(ThrownTrident.class,
			player.getBoundingBox().inflate(TRIDENT_RANGE), trident -> trident.isNoPhysics() && trident.getOwner() == player);
		boolean before = tridentReturning;
		tridentReturning = !returning.isEmpty();
		for (ThrownTrident trident : returning) {
			if (!before) {
				RecallSparks.leave(trident);
			}
			RecallSparks.fly(trident);
		}
		if (before && !tridentReturning && tridentAway > 0) {
			RecallSparks.caught(player);
		}
	}

	private void play(Play next) {
		if (play != null && weight.now > 0) {
			previous = play;
			fade.set(0);
		} else {
			previous = null;
			fade.set(1);
		}
		play = next;
		going = true;
	}

	private void begin(Player player, Hold wanted) {
		InteractionHand hand = player.isUsingItem() ? player.getUsedItemHand() : InteractionHand.MAIN_HAND;
		way = 1;
		boolean wound = hold == Hold.WIND;
		play(switch (wanted) {
			case BOW -> new Play(BowGestures.BOW, player, hand, 1, OtherHand.JOINED, 0.3);
			case WIND -> new Play(BowGestures.CROSSBOW, player, hand, 0, OtherHand.JOINED, 0.3);
			case AIM -> new Play(BowGestures.CROSSBOW, player, loadedCrossbow(player), 1, OtherHand.JOINED, wound ? BowGestures.WOUND_TIME : 1.9);
			case BLOCK -> new Play(WeaponGestures.SHIELD, player, hand, 0.7, OtherHand.LOOSE, 0.1);
			case TRIDENT -> new Play(WeaponGestures.TRIDENT_THROW, player, hand, 1, OtherHand.LOOSE, 0.12);
			case RECALL -> new Play(WeaponGestures.TRIDENT_THROW, player, hand, 0, OtherHand.JOINED, WeaponGestures.RECALL_TIME);
			case CHARGE -> new Play(WeaponGestures.SPEAR_CHARGE, player, hand, 1, OtherHand.LOOSE, 0);
			case BRUSH -> new Play(ToolGestures.BRUSH, player, hand, 0.4, OtherHand.LOOSE, 0.1);
			case LOOK -> new Play(HandGestures.SPYGLASS, player, hand, 0, OtherHand.BUSY, 0);
			case HORN -> new Play(ToolGestures.HORN, player, hand, 0.5, OtherHand.LOOSE, 0.3);
			case EAT -> new Play(HandGestures.EAT, player, hand, 0.3, OtherHand.LOOSE, 0);
			case DRINK -> new Play(HandGestures.DRINK, player, hand, 0.3, OtherHand.LOOSE, 0);
			case FISH -> new Play(ToolGestures.ROD, player, rod(player), 0.4, OtherHand.LOOSE, Strikes.CAST.end());
			case RAISE -> new Play(WeaponGestures.MACE, player, hand, 0.4, OtherHand.JOINED, 2.2);
			case NONE -> throw new IllegalArgumentException();
		});
		hold = wanted;
	}

	/** Le geste tenu s'arrête : la flèche part, le trident est lancé... ou il baisse simplement les bras. */
	private void release(Player player) {
		Hold ended = hold;
		hold = Hold.NONE;
		if (play == null) {
			return;
		}
		boolean same = switch (ended) {
			case BOW -> player.getItemInHand(play.hand).getItem() instanceof BowItem;
			case AIM -> player.getItemInHand(play.hand).getItem() instanceof CrossbowItem;
			default -> true;
		};
		switch (ended) {
			case BOW -> {
				if (same && BowItem.getPowerForTime(usedTicks) >= 0.1F) {
					finish(player, BowGestures.SHOT_TIME - 0.01, 2.44);
					return;
				}
			}
			case AIM -> {
				if (same && loadedCrossbow(player) == null) {
					finish(player, BowGestures.BOLT_TIME - 0.02, 3.5);
					return;
				}
			}
			case TRIDENT -> {
				if (usedTicks >= TRIDENT_READY) {
					tridentAway = TRIDENT_AWAY;
					finish(player, 1.24, 1.8);
					return;
				}
			}
			case RECALL -> {
				finish(player, 2.94, 3.86);
				return;
			}
			case WIND -> {
				// La corde est tendue : il épaule.
				if (loadedCrossbow(player) != null) {
					hold = Hold.WIND;
					begin(player, Hold.AIM);
					return;
				}
			}
			default -> {
			}
		}
		going = false;
	}

	private void finish(Player player, double from, double end) {
		Play next = new Play(play.gesture, player, play.hand, play.aim, play.otherHand, from);
		next.strike = new Strike(from, from, end);
		play(next);
		locked = RELEASE_TICKS;
	}

	private void strike(Player player, InteractionHand hand, boolean steady, double fallen) {
		ItemStack item = player.getItemInHand(hand);
		if (item.isEmpty()) {
			item = held[hand.ordinal()];
		}
		if (item.getItem() instanceof FishingRodItem) {
			start(player, hand, new Strikes(ToolGestures.ROD, 0.4, OtherHand.LOOSE, List.of(player.fishing == null ? Strikes.CAST : Strikes.REEL)), true);
			return;
		}
		if (item.getItem() instanceof MaceItem && fallen > SMASH_FALL) {
			start(player, hand, new Strikes(WeaponGestures.MACE, 0.4, OtherHand.JOINED, List.of(Strikes.SMASH)), true);
			return;
		}
		Minecraft minecraft = Minecraft.getInstance();
		boolean self = player == minecraft.player;
		boolean touching = self && minecraft.options.keyUse.isDown() && !minecraft.options.keyAttack.isDown();
		boolean breaking = self && minecraft.options.keyAttack.isDown();
		boolean working = self ? steady && minecraft.gameMode != null && minecraft.gameMode.isDestroying() : steadySwings >= WORKING_SWINGS;
		InteractionHand other = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
		Strikes strikes = Strikes.of(item, touching, breaking, working, player.getItemInHand(other).isEmpty());
		boolean same = going && play != null && play.strikes != null && play.gesture == strikes.gesture() && play.hand == hand;
		if (same && play.strike != null && (steady && strikes.gesture() != HandGestures.PLACE || play.time.now < play.strike.impact() + RECOVERY)) {
			// Le coup en cours va jusqu'au bout ; le suivant s'enchaînera.
			return;
		}
		start(player, hand, strikes, false);
	}

	private void start(Player player, InteractionHand hand, Strikes strikes, boolean whole) {
		boolean same = play != null && play.gesture == strikes.gesture();
		strikeIndex = pick(player, strikes, same);
		Strike strike = strikes.all().get(strikeIndex);
		double from = whole ? strike.start() : Math.max(strike.start(), strike.impact() - WINDUP * STRIKE_SPEED);
		Play next = new Play(strikes.gesture(), player, hand, strikes.aim(), strikes.otherHand(), from);
		next.strike = strike;
		next.strikes = strikes;
		play(next);
		hold = Hold.NONE;
	}

	/** Un coup au hasard, jamais deux fois le même de suite ; les poings, eux, alternent. */
	private int pick(Player player, Strikes strikes, boolean same) {
		int count = strikes.all().size();
		if (count == 1) {
			return 0;
		}
		if (!same || strikeIndex < 0 || strikeIndex >= count) {
			// Pour casser un bloc, il commence toujours par un direct du droit, bien visible.
			return strikes.gesture() == HandGestures.FISTS ? 0 : player.getRandom().nextInt(count);
		}
		int step = strikes.gesture() == HandGestures.FISTS ? 1 : 1 + player.getRandom().nextInt(count - 1);
		return (strikeIndex + step) % count;
	}

	/** Poursuit un coup, puis le suivant s'il frappe toujours. */
	private void advance(Player player) {
		double next = play.time.now + TICK * (play.strikes == null ? 1 : STRIKE_SPEED);
		if (play.strikes != null && play.time.now < play.strike.impact() && next >= play.strike.impact()) {
			impact(player);
		}
		if (next < play.strike.end()) {
			play.time.next(next);
			return;
		}
		if (play.strikes == null || sinceSwing > STEADY || steadySwings == 0) {
			play.time.next(play.strike.end());
			going = false;
			return;
		}
		int index = (strikeIndex + 1) % play.strikes.all().size();
		Strike strike = play.strikes.all().get(index);
		if (index != 0 && strike.start() == play.strike.end()) {
			// Le geste continue tout seul vers le coup suivant.
			strikeIndex = index;
			play.strike = strike;
			play.time.next(next);
		} else {
			start(player, play.hand, new Strikes(play.gesture, play.aim, play.otherHand, play.strikes.all()), true);
		}
	}

	/** Le coup porte. */
	private void impact(Player player) {
		if (play.strike == Strikes.SMASH) {
			PlayerDust.smash(player);
		} else if (play.gesture == ToolGestures.PICKAXE || play.gesture == ToolGestures.AXE || play.gesture == ToolGestures.SHOVEL || play.gesture == ToolGestures.HOE) {
			PlayerDust.strike(player);
		}
	}

	/** Fait vivre un geste qui dure. */
	private void hold(Player player) {
		Smooth time = play.time;
		int ticks = player.getTicksUsingItem();
		switch (hold) {
			case BOW -> {
				if (time.now < BowGestures.DRAWN_TIME) {
					time.approach(between(BowGestures.DRAW_TIME, BowGestures.DRAWN_TIME, ticks / 20.0), 0.16);
				} else {
					// Corde bandée : il tremble sous l'effort.
					sway(time, BowGestures.DRAWN_TIME, BowGestures.SHOT_TIME - 0.04, 0.8);
				}
			}
			case WIND -> {
				double wound = (double) ticks / CrossbowItem.getChargeDuration(player.getUseItem(), player);
				time.approach(between(BowGestures.WIND_TIME, BowGestures.WOUND_TIME, wound), 0.16);
			}
			case AIM -> time.approach(BowGestures.AIM_TIME, 2 * TICK);
			case BLOCK -> {
				if (blocked) {
					Play hit = new Play(play.gesture, player, play.hand, play.aim, play.otherHand, 0.88);
					play(hit);
				} else if (time.now >= 0.88) {
					time.next(time.now < 1.12 ? time.now + TICK : 1.12);
				} else {
					time.approach(0.6, 3 * TICK);
				}
			}
			case TRIDENT -> {
				if (time.now < 1.1) {
					time.next(time.now + 1.8 * TICK);
				} else {
					sway(time, 1.1, 1.2, 0.15);
				}
			}
			case RECALL -> {
				if (time.now < 2.62) {
					time.next(time.now + TICK);
				} else {
					sway(time, 2.62, 2.82, 0.6);
				}
			}
			case BRUSH -> {
				if (time.now + TICK < 2.47) {
					time.next(time.now + TICK);
				} else {
					play(new Play(play.gesture, player, play.hand, play.aim, play.otherHand, 0.42));
				}
			}
			case HORN -> {
				if (time.now < 0.95) {
					time.next(time.now + 1.8 * TICK);
				} else {
					sway(time, 0.95, 2.1, 1);
				}
			}
			case FISH -> sway(time, Strikes.CAST.end(), 2.2, 0.5);
			case RAISE -> time.next(Math.min(2.6, time.now + 1.6 * TICK));
			default -> time.next(time.now + TICK);
		}
	}

	private static double between(double from, double to, double amount) {
		return from + (to - from) * Math.clamp(amount, 0, 1);
	}

	/** Va et vient sans fin entre deux instants du geste. */
	private void sway(Smooth time, double from, double to, double speed) {
		if (time.now >= to) {
			way = -1;
		} else if (time.now <= from) {
			way = 1;
		}
		time.next(time.now + way * speed * TICK);
	}

	/** Le geste à cet instant, ou null s'il n'y en a pas. */
	@Nullable GestureFrame frame(Player player, double partial) {
		if (play == null || weight.at(partial) <= 0) {
			return null;
		}
		GestureFrame frame = play.frame(player, partial);
		return previous == null ? frame : previous.frame(player, partial).blend(frame, Curve.smooth(fade.at(partial), 0, 1));
	}

	/** À la première personne, le jeu garde ses propres gestes pour ce qui se tient devant les yeux. */
	private static boolean isSeen(Play play) {
		return play.strike != null || play.gesture == BowGestures.BOW || play.gesture == BowGestures.CROSSBOW || play.gesture == WeaponGestures.TRIDENT_THROW
			|| play.gesture == ToolGestures.ROD || play.gesture == WeaponGestures.MACE || play.gesture == HandGestures.EAT || play.gesture == HandGestures.DRINK
			|| play.gesture == ToolGestures.HORN || play.gesture == ToolGestures.BRUSH || play.gesture == WeaponGestures.SPEAR_CHARGE;
	}

	/** Le geste que voit le joueur lui-même, ou null si le jeu s'en charge. */
	@Nullable GestureFrame ownView(Player player, double partial) {
		if (play == null || !isSeen(play)) {
			return null;
		}
		return previous != null && isSeen(previous) ? frame(player, partial) : weight.at(partial) <= 0 ? null : play.frame(player, partial);
	}

	/** Son arme laisse-t-elle une traînée ? */
	private boolean leavesTrail(Player player) {
		return play != null && play.strike != null && play.strikes != null && SwingTrail.Edge.of(player.getItemInHand(play.hand)) != null;
	}

	/** Les instants de son coup, du plus récent au plus ancien, où regarder pour dessiner la traînée. */
	private double[] looks(double partial) {
		double[] times = new double[SwingTrail.LOOKS + 1];
		for (int i = 0; i < times.length; i++) {
			times[i] = Math.max(play.start, play.time.at(partial) - i * SwingTrail.LOOK_BACK);
		}
		return times;
	}

	/** Où en était son coup juste avant, du plus récent au plus ancien ; vide si son arme ne laisse pas de traînée. */
	List<GestureFrame> recent(Player player, double partial) {
		List<GestureFrame> frames = new ArrayList<>();
		if (leavesTrail(player)) {
			for (double time : looks(partial)) {
				frames.add(play.frameAt(player, time));
			}
		}
		return frames;
	}

	/** De même, à la première personne. */
	List<ItemView> recentViews(Player player, double partial) {
		List<ItemView> views = new ArrayList<>();
		if (leavesTrail(player)) {
			for (double time : looks(partial)) {
				ItemView view = play.view(player, time);
				if (view != null) {
					views.add(view);
				}
			}
		}
		return views;
	}

	/** Ce qu'il tient tel qu'il le voit, ou null s'il se bat à mains nues. */
	@Nullable ItemView view(Player player, double partial) {
		ItemView now = play == null ? null : play.view(player, play.time.at(partial));
		ItemView before = now == null || previous == null ? null : previous.view(player, previous.time.at(partial));
		return before == null ? now : before.towards(now, Curve.smooth(fade.at(partial), 0, 1));
	}

	/** De 0 à 1 : à quel point son bouclier est levé, puis à quel point il encaisse. */
	double raised(double partial) {
		return hold == Hold.BLOCK ? weight.at(partial) : 1;
	}

	double shock(double partial) {
		double time = hold == Hold.BLOCK ? play.time.at(partial) : 0;
		return Curve.smooth(time, 0.86, 0.93) * (1 - Curve.smooth(time, 0.93, 1.12));
	}

	/**
	 * Une fois le corps placé, amène la longue-vue à son œil.
	 *
	 * @return comment l'objet s'écarte de sa place habituelle, ou null s'il n'y a pas de longue-vue
	 */
	@Nullable Matrix4d lookThrough(Player player, GestureFrame frame, PlayerPose pose, double raised, double pitch, double yaw) {
		boolean mirrored = frame.acting() == HumanoidArm.LEFT;
		PlayerPose body = mirrored ? pose.mirror() : pose;
		GesturePose looking = HandGestures.lookThrough(body, PlayerPose.rotation(pitch, mirrored ? -yaw : yaw, 0), raised);
		PlayerPose result = mirrored ? looking.body().mirror() : looking.body();
		for (PlayerJoint joint : PlayerJoint.ALL) {
			pose.get(joint).set(result.get(joint));
		}
		return HeldShape.of(player.getItemInHand(play.hand), false) == HeldShape.SPYGLASS ? looking.shift(false, mirrored, HeldShape.SPYGLASS) : null;
	}
}
