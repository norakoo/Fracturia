package com.norako.fracturia.client.dimension.end.entity.enderman;

import static com.norako.fracturia.client.dimension.end.entity.enderman.JerkyMotion.beat;
import static com.norako.fracturia.client.dimension.end.entity.enderman.JerkyMotion.beats;
import static com.norako.fracturia.client.dimension.end.entity.enderman.JerkyMotion.blink;

import com.norako.fracturia.client.dimension.end.entity.enderman.JerkyMotion.Beat;
import com.norako.fracturia.client.dimension.end.entity.enderman.JerkyMotion.Blink;
import java.util.function.DoubleFunction;

/** Le rythme des saccades de l'Enderman, pour chacun de ses mouvements. */
final class EndermanMotions {
	/** Pixels parcourus par seconde d'animation : la vraie distance fait avancer ses jambes, donc ses pieds ne glissent pas. */
	static final double WALK_SPEED = 40;
	static final double RUN_SPEED = 80 / EndermanGestures.RUN_TIME;

	private static final Blink[] NO_BLINK = {};
	private static final Beat[] STEPS = beats(beat(0.16, 0.28), beat(0.42, 0.55), beat(0.76, 0.88), beat(1.02, 1.15));

	static final JerkyMotion CALM = new JerkyMotion(EndermanGestures.CALM::at, EndermanGestures.CALM_TIME, true, 0, 1.6,
		beats(beat(0, 0.3), beat(1.55, 2.9), beat(1.75, 3.0), beat(2.9, 3.5), beat(3.5, 4.3), beat(3.6, 3.7), beat(3.68, 4.5), beat(3.78, 4.2),
			beat(3.86, 5.0), beat(4.9, 5.4), beat(5.75, 6.9), beat(6.9, 7.4)),
		new Blink[]{blink(2.35, 0.07, 15, -5), blink(2.42, 0.05, -13, 4), blink(6.35, 0.06, -17, 3), blink(6.47, 0.05, 11, -6)});

	static final JerkyMotion WALK = new JerkyMotion(EndermanGestures.WALK::at, EndermanGestures.WALK_TIME, true, WALK_SPEED, 0.9, STEPS, NO_BLINK);
	static final JerkyMotion CARRY = new JerkyMotion(EndermanGestures.CARRY::at, EndermanGestures.WALK_TIME, true, WALK_SPEED, 0, STEPS, NO_BLINK);
	static final JerkyMotion RUN = new JerkyMotion(EndermanGestures.RUN::at, EndermanGestures.RUN_TIME, true, RUN_SPEED, 0.6,
		beats(beat(0.10, 0.19, 0.3, -6), beat(0.30, 0.41, 0.3, 5), beat(0.54, 0.63, 0.3, 7), beat(0.74, 0.85, 0.3, -5)), NO_BLINK);

	static final JerkyMotion GAZE = new JerkyMotion(EndermanGestures.GAZE::at, EndermanGestures.GAZE_TIME, true, 0, 0,
		beats(beat(0, 0.2, 0.4), beat(1.5, 1.7, 0.4), beat(2.75, 3.4, 0.3), beat(2.9, 2.9, 0.2), beat(2.98, 3.6, 0.4), beat(4.5, 4.7, 0.4), beat(5.5, 5.9, 0.4)), NO_BLINK);

	static final JerkyMotion GUARD = new JerkyMotion(EndermanGestures.GUARD::at, EndermanGestures.GUARD_TIME, true, 0, 0,
		beats(beat(0, 0, 0.6), beat(0.7, 0.9, 0.6), beat(1.4, 1.5, 0.6)), new Blink[]{blink(1.1, 0.05, 10, 2), blink(1.15, 0.04, -8, 0)});

	/** Il apparaît en face du bloc, puis se baisse en un seul saut. */
	static final JerkyMotion GRAB = new JerkyMotion(EndermanGestures.GRAB::at, EndermanGestures.GRAB_TIME, false, 0, 0,
		beats(beat(0, 0, 0.4), beat(0.25, 1.09, 0.3), beat(0.8, 1.255, 0.6), beat(1.35, 2.12), beat(1.95, 2.5), beat(2.05, 2.38), beat(2.13, 2.75),
			beat(2.55, EndermanGestures.GRAB_TIME)),
		new Blink[]{blink(1.61, 0.05, 9, 0)});

	/** Il se baisse et se relève en un seul saut, lui aussi. */
	static final JerkyMotion PLACE = new JerkyMotion(EndermanPlacing.GESTURE::at, EndermanPlacing.TIME, false, 0, 0,
		beats(beat(0, 0, 0.4), beat(0.5, 1.09, 0.3), beat(0.98, 1.26, 0.2), beat(1.3, 2.12), beat(1.85, 2.5), beat(1.95, 2.38), beat(2.03, 2.75),
			beat(2.5, EndermanPlacing.TIME)),
		new Blink[]{blink(1.56, 0.05, -9, 0)});

	static final JerkyMotion RAGE = new JerkyMotion(EndermanGestures.RAGE::at, EndermanGestures.RAGE_TIME, false, 0, 0.8,
		beats(beat(0, 0), beat(0.42, 0.95), beat(0.95, 1.2), beat(1.12, 1.42), beat(1.26, 1.3), beat(1.34, 1.6), beat(1.5, 1.5), beat(1.56, 1.7),
			beat(1.74, 1.92, 1), beat(3.0, 3.3), beat(3.12, 3.05), beat(3.2, 3.6), beat(3.6, EndermanGestures.RAGE_TIME)),
		new Blink[]{blink(1.98, 0.05, -13, 0), blink(2.06, 0.05, 14, -4), blink(2.3, 0.06, 10, 5), blink(2.52, 0.04, -9, -6), blink(2.6, 0.05, 16, 0),
			blink(2.68, 0.04, -15, 3), blink(2.84, 0.05, 9, -5)});

	/** Il disparaît, le bras est levé ; il disparaît encore, il a déjà frappé. */
	static final JerkyMotion CLAW_RIGHT = claw(EndermanGestures.CLAW::at, 1);
	static final JerkyMotion CLAW_LEFT = claw(t -> EndermanGestures.CLAW.at(t).mirrored(), -1);

	private static JerkyMotion claw(DoubleFunction<EndermanPose> gesture, int side) {
		return new JerkyMotion(gesture, EndermanGestures.CLAW_TIME, false, 0, 0.4,
			beats(beat(0, 0, 0.6), beat(0.06, 0.12, 0.18, -11 * side), beat(0.22, EndermanGestures.IMPACT + 0.045, 0.35, 3 * side),
				beat(0.5, 0.62, 0.18, 3 * side), beat(0.68, 0.86), beat(0.86, EndermanGestures.CLAW_TIME)), NO_BLINK);
	}

	/** Juste après une téléportation. */
	static final JerkyMotion ARRIVE = new JerkyMotion(EndermanGestures::arrive, EndermanGestures.ARRIVE_TIME, false, 0, 0,
		beats(beat(0, 0, 1), beat(0.34, 0.4), beat(0.62, 0.72), beat(0.9, 0.86), beat(0.96, 1.25)), NO_BLINK);

	static final JerkyMotion HURT = new JerkyMotion(EndermanGestures.HURT::at, EndermanGestures.HURT_TIME, false, 0, 0.4,
		beats(beat(0, 0.075, 0.5), beat(0.13, 0.2, 0.4), beat(0.27, 0.5), beat(0.36, 0.4), beat(0.42, 0.72), beat(0.8, EndermanGestures.HURT_TIME)),
		new Blink[]{blink(0.13, 0.07, -15, 6), blink(0.27, 0.06, 13, 9), blink(0.36, 0.06, -8, 3)});

	static final JerkyMotion DEATH = new JerkyMotion(EndermanGestures.DEATH::at, EndermanGestures.DEATH_TIME, false, 0, 0.6,
		beats(beat(0, 0.08, 0.5), beat(0.16, 0.3, 0.4), beat(0.4, 0.62), beat(0.72, 0.95), beat(0.86, 0.8), beat(0.92, 1.15), beat(1.06, 1.2, 1),
			beat(2.0, 2.1), beat(2.1, 1.95), beat(2.16, 2.3, 1)),
		new Blink[]{blink(1.25, 0.06, -12, 0), blink(1.45, 0.05, 13, 4), blink(1.6, 0.05, -10, -5), blink(1.7, 0.05, 15, 0), blink(1.79, 0.04, -16, 4),
			blink(1.86, 0.04, 11, -3), blink(1.92, 0.04, -9, 0)});

	private EndermanMotions() {
	}
}
