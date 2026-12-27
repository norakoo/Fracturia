package com.norako.fracturia.client.dimension.sift.entity.hunter;

import com.geckolib.cache.model.GeoBone;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.PerBoneRender;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.norako.fracturia.client.dimension.sift.entity.harmonizer.LightShapes;
import com.norako.fracturia.client.dimension.sift.entity.trapper.ClawTrail;
import com.norako.fracturia.dimension.sift.entity.hunter.Hunter;
import com.norako.fracturia.dimension.sift.entity.hunter.HunterAction;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BiConsumer;

/**
 * Les lumières du Hunter : sa chaîne magique et ce qui lie sa proie, la traînée de ses griffes, les âmes qu'il ramasse avant
 * son onde, et les étoiles qui tournent autour de sa tête quand il est étourdi. Les temps sont ceux des animations, en ticks.
 */
final class HunterLightLayer<R extends EntityRenderState & GeoRenderState> extends GeoRenderLayer<Hunter, Void, R> {
	private static final DataTicket<Moment> MOMENT = DataTicket.create("fracturia_hunter_moment", Moment.class);
	private static final float PIXEL = 1.0F / 16.0F;

	private static final int CLAWS = 3;
	/** Longueur d'une griffe sous son os, en pixels, et l'endroit où il tient la chaîne. */
	private static final float CLAW_LENGTH = 12.0F;
	private static final float GRIP = 6.0F;

	/** La chaîne tournoie au-dessus de lui, fait un tour en SPIN ticks, puis part. */
	private static final float WHIRL_START = 2.5F;
	private static final float WHIRL_FULL = 8.5F;
	private static final float WHIRL_RADIUS = 1.05F;
	private static final float SPIN = 6.0F;
	private static final int CHAIN_POINTS = 26;
	/** Manquée, elle revient vers lui à cette vitesse, en part de sa longueur par tick. */
	private static final float RETRACT = 0.2F;
	/** On la dessine un peu en retard, sinon elle traverse sa proie avant qu'on sache qu'elle est prise. */
	private static final float LATE = 1.5F;
	private static final float PULL = 24.0F;
	private static final float PULLED = 33.0F;
	/** Il la lâche au moment de bondir : elle s'efface jusqu'à sa proie. */
	private static final float DROP_START = 5.0F;
	private static final float DROP_END = 11.0F;
	private static final float SHATTER = 10.0F;

	/** Quand ses griffes s'abattent : début et fin. */
	private static final float POUNCE_START = 13.0F;
	private static final float POUNCE_END = 17.2F;
	private static final float STOMP_START = 12.4F;
	private static final float STOMP_END = 15.2F;
	private static final float TRAIL_FADE = 2.8F;

	private static final float GATHER_START = 7.0F;
	private static final float GATHER_END = 12.0F;
	private static final float RELEASE = 14.4F;
	/** Le choc de ses pieds au sol, puis combien de temps il s'étale. */
	private static final float LANDING = 17.5F;
	private static final float IMPACT = 10.0F;
	private static final float IMPACT_RADIUS = 2.6F;
	private static final int MOTES = 8;

	private static final Vector3f EAST = new Vector3f(1.0F, 0.0F, 0.0F);
	private static final Vector3f NORTH = new Vector3f(0.0F, 0.0F, -1.0F);
	private static final int[] MOTE_COLORS = {HunterColors.MINT, HunterColors.CYAN, HunterColors.ORANGE};

	/**
	 * Où il en est, pour cette image. Les positions sont en blocs depuis ses pieds, dans le repère de son modèle.
	 *
	 * @param target où va le bout de la chaîne
	 * @param prey   les pieds de celui qui est pris, s'il y en a un
	 */
	private record Moment(HunterAction action, float time, float age, Vector3f target, @Nullable Prey prey, Memory memory) {
	}

	private record Prey(Vector3f feet, float width, float height) {
	}

	/** Ce qu'on retient d'un Hunter d'une image à l'autre : la traînée de ses griffes, et où il tenait sa dernière proie. */
	private static final class Memory {
		private final Map<String, ClawTrail> trails = new HashMap<>();
		private @Nullable Vec3 lastPrey;
		private float lastPreyHeight;
		private float caughtAt;
	}

	private final Map<Hunter, Memory> memories = new WeakHashMap<>();

	HunterLightLayer(HunterRenderer<R> renderer) {
		super(renderer);
	}

	@Override
	public void addRenderData(Hunter hunter, Void unused, R state, float partialTick) {
		Memory memory = memories.computeIfAbsent(hunter, key -> new Memory());
		Vec3 feet = hunter.getPosition(partialTick);
		float turn = (Mth.rotLerp(partialTick, hunter.yBodyRotO, hunter.yBodyRot) - 180.0F) * Mth.DEG_TO_RAD;
		float time = hunter.actionTime(partialTick);
		LivingEntity caught = hunter.prey();
		Prey prey = null;
		if (caught != null) {
			if (memory.lastPrey == null) {
				memory.caughtAt = hunter.tickCount + partialTick;
			}
			memory.lastPrey = caught.getPosition(partialTick);
			memory.lastPreyHeight = caught.getBbHeight();
			prey = new Prey(toModel(feet.vectorTo(memory.lastPrey).toVector3f(), turn), caught.getBbWidth(), caught.getBbHeight());
		} else if (memory.lastPrey != null) {
			// Sa proie vient d'être libérée : on se souvient d'où, le temps que la chaîne éclate
			if (hunter.action() == HunterAction.POUNCE && time < Hunter.STRIKE + SHATTER) {
				prey = new Prey(toModel(feet.vectorTo(memory.lastPrey).toVector3f(), turn), 0.0F, memory.lastPreyHeight);
			} else {
				memory.lastPrey = null;
			}
		}
		state.addGeckolibData(MOMENT, new Moment(hunter.action(), time, hunter.tickCount + partialTick, toModel(new Vector3f(hunter.chainEnd()), turn), prey, memory));
	}

	/** Du monde vers son modèle, qui tourne avec son corps. */
	private static Vector3f toModel(Vector3f way, float turn) {
		return way.rotateY(turn);
	}

	@Override
	public void addPerBoneRender(RenderPassInfo<R> pass, BiConsumer<GeoBone, PerBoneRender<R>> consumer) {
		Moment moment = pass.renderState().getGeckolibData(MOMENT);
		if (moment == null || !pass.willRender()) {
			return;
		}
		float time = moment.time;
		switch (moment.action) {
			case LASSO -> on(pass, consumer, "left_claw_1", (light, halo, bone) -> lasso(light, halo, tip(bone, GRIP), moment));
			case POUNCE -> {
				trails(pass, consumer, moment, POUNCE_START, POUNCE_END);
				if (moment.prey != null) {
					on(pass, consumer, "left_claw_1", (light, halo, bone) -> pounce(light, halo, tip(bone, GRIP), moment));
				}
			}
			case SOUL_STOMP -> {
				float power = smooth(time, GATHER_START, GATHER_END) * (1.0F - smooth(time, RELEASE, RELEASE + 1.0F));
				if (power > 0.0F) {
					on(pass, consumer, "left_claw_1", (light, halo, bone) -> gather(light, halo, bone, time, power, 0));
					on(pass, consumer, "right_claw_1", (light, halo, bone) -> gather(light, halo, bone, time, power, MOTES));
				}
				trails(pass, consumer, moment, STOMP_START, STOMP_END);
				float impact = (time - LANDING) / IMPACT;
				if (impact > 0.0F && impact < 1.0F) {
					on(pass, consumer, "root", (light, halo, bone) -> impact(light, impact));
				}
			}
			case STUN -> on(pass, consumer, "head", (light, halo, bone) -> stars(light, bone, moment.age));
			default -> {
			}
		}
	}

	private interface Drawing {
		/** @param bone passe d'un point de l'os, en blocs, au même point du modèle entier */
		void draw(LightShapes light, LightShapes halo, Matrix4f bone);
	}

	/** Dessine dans le repère du modèle entier, à l'endroit où l'os se trouve dans cette pose. */
	private static <R extends GeoRenderState> void on(RenderPassInfo<R> pass, BiConsumer<GeoBone, PerBoneRender<R>> consumer, String name, Drawing drawing) {
		pass.model().getBone(name).ifPresent(found -> consumer.accept(found, (posed, unused, collector) -> {
			Matrix4f bone = new Matrix4f(posed.getModelRenderMatrixState()).invert().mul(posed.poseStack().last().pose());
			LightShapes light = new LightShapes();
			LightShapes halo = new LightShapes();
			drawing.draw(light, halo, bone);
			posed.poseStack().pushPose();
			posed.poseStack().last().set(posed.getModelRenderMatrixPose());
			light.submit(posed.poseStack(), collector.order(1));
			halo.submit(posed.poseStack(), collector.order(2));
			posed.poseStack().popPose();
		}));
	}

	private static Vector3f tip(Matrix4f bone, float down) {
		return bone.transformPosition(0.0F, -down * PIXEL, 0.0F, new Vector3f());
	}

	// ---- La chaîne

	private static void lasso(LightShapes light, LightShapes halo, Vector3f hand, Moment moment) {
		if (moment.time < Hunter.THROW) {
			whirl(light, halo, hand, moment);
		} else if (moment.prey != null) {
			float hold = smooth(moment.age, moment.memory.caughtAt, moment.memory.caughtAt + 2.0F);
			SoulChain.bind(light, moment.prey.feet, moment.prey.width, moment.prey.height, moment.age, hold);
			// Molle tant qu'il ne tire pas, puis tendue et qui vibre
			float tight = smooth(moment.time, PULL - 1.0F, PULL + 1.0F);
			float loose = 1.0F - smooth(moment.time, PULLED, PULLED + 3.0F);
			SoulChain.draw(light, halo, hanging(hand, chest(moment.prey), 0.45F * (1.0F - tight * loose), 0.07F * tight * loose, moment.age), moment.age, false);
		} else {
			fly(light, halo, hand, moment);
		}
	}

	/** Elle tournoie au-dessus de sa main, de plus en plus large. */
	private static void whirl(LightShapes light, LightShapes halo, Vector3f hand, Moment moment) {
		float power = smooth(moment.time, WHIRL_START, WHIRL_FULL);
		if (power <= 0.0F) {
			return;
		}
		Vector3f center = new Vector3f(0.0F, 0.55F * power, 0.0F).add(hand);
		float lead = Mth.TWO_PI * (moment.time - Hunter.THROW) / SPIN - Mth.HALF_PI;
		Vector3f[] path = new Vector3f[CHAIN_POINTS];
		path[0] = hand;
		for (int i = 1; i < path.length; i++) {
			float way = (float) i / (path.length - 1);
			float angle = lead - (1.0F - way) * 4.6F;
			float away = WHIRL_RADIUS * power * (0.25F + 0.75F * way);
			path[i] = new Vector3f(Mth.cos(angle) * away, 0.12F * way * (1.0F - Mth.sin(angle)), Mth.sin(angle) * away).add(center);
		}
		SoulChain.draw(light, halo, path, moment.age, true);
		light.ring(center, EAST, NORTH, WHIRL_RADIUS * power, 0.03F, 0.08F, 40, 0.0F, HunterColors.CYAN, 0.4F * power);
	}

	/** Lancée, elle file en ondulant ; si elle ne prend personne, elle revient. */
	private static void fly(LightShapes light, LightShapes halo, Vector3f hand, Moment moment) {
		float length = Math.max(0.5F, moment.target.length());
		float flown = moment.time - Hunter.THROW - LATE;
		float out = flown * Hunter.CHAIN_SPEED / length;
		float reach = out <= 1.0F ? out : 1.0F - (flown - length / Hunter.CHAIN_SPEED) * RETRACT;
		if (reach <= 0.04F) {
			return;
		}
		Vector3f end = new Vector3f(moment.target).sub(hand).mul(reach).add(hand);
		Vector3f[] path = hanging(hand, end, 0.2F, 0.0F, moment.age);
		Vector3f side = new Vector3f(end).sub(hand).cross(0.0F, 1.0F, 0.0F).normalize();
		float wave = out <= 1.0F ? 0.55F * (1.0F - out) : 0.15F;
		for (int i = 0; i < path.length; i++) {
			float way = (float) i / (path.length - 1);
			path[i].add(new Vector3f(side).mul(wave * Mth.sin(way * 13.0F - moment.age * 1.5F) * Mth.sin(way * Mth.PI)));
		}
		SoulChain.draw(light, halo, path, moment.age, true);
	}

	/** Il lâche la chaîne et bondit ; sa proie reste liée jusqu'au choc, puis tout éclate. */
	private static void pounce(LightShapes light, LightShapes halo, Vector3f hand, Moment moment) {
		Prey prey = moment.prey;
		if (prey == null) {
			return;
		}
		if (prey.width > 0.0F) {
			SoulChain.bind(light, prey.feet, prey.width, prey.height, moment.age, 1.0F);
			float dropped = smooth(moment.time, DROP_START, DROP_END);
			if (dropped < 0.9F) {
				Vector3f chest = chest(prey);
				SoulChain.draw(light, halo, hanging(new Vector3f(chest).sub(hand).mul(dropped).add(hand), chest, 0.45F * (1.0F - dropped), 0.0F, moment.age), moment.age, false);
			}
		} else {
			SoulChain.shatter(light, prey.feet, prey.height, Mth.clamp((moment.time - Hunter.STRIKE) / SHATTER, 0.0F, 1.0F));
		}
	}

	private static Vector3f chest(Prey prey) {
		return new Vector3f(0.0F, prey.height * 0.55F, 0.0F).add(prey.feet);
	}

	/** Une chaîne tenue par ses deux bouts. @param sag de combien elle pend, @param shiver de combien elle tremble */
	private static Vector3f[] hanging(Vector3f from, Vector3f to, float sag, float shiver, float age) {
		Vector3f[] path = new Vector3f[CHAIN_POINTS];
		for (int i = 0; i < path.length; i++) {
			float way = (float) i / (path.length - 1);
			float middle = 4.0F * way * (1.0F - way);
			path[i] = new Vector3f(to).sub(from).mul(way).add(from).add(0.0F, middle * (shiver * Mth.sin(i * 1.7F + age * 4.0F) - sag), 0.0F);
		}
		return path;
	}

	// ---- Les autres lumières

	private static void gather(LightShapes light, LightShapes halo, Matrix4f bone, float time, float power, int seed) {
		Vector3f hand = tip(bone, CLAW_LENGTH * 0.75F);
		halo.ball(hand, (4.0F + 4.0F * power) * PIXEL * 1.3F, HunterColors.CYAN, 0.7F * power);
		light.cube(false, hand, 3.0F * power * PIXEL, time * 0.3F, HunterColors.MINT, power);
		for (int i = 0; i < MOTES; i++) {
			// Des âmes qui se resserrent sur ses griffes, chacune à son rythme
			float way = Mth.frac(time * 0.12F + (i + seed) * 0.37F);
			float angle = (i + seed) * 2.4F;
			float away = 1.25F * (1.0F - way);
			Vector3f at = new Vector3f(Mth.cos(angle) * away, Mth.sin(angle * 1.7F) * away, Mth.sin(angle) * away).add(hand);
			light.cube(false, at, 2.0F * way * power * PIXEL, angle, MOTE_COLORS[i % MOTE_COLORS.length], 1.0F);
		}
	}

	private static void impact(LightShapes light, float impact) {
		float left = 1.0F - impact;
		float radius = IMPACT_RADIUS * (1.0F - (float) Math.exp(-impact * 4.0F));
		light.ring(new Vector3f(0.0F, 0.02F, 0.0F), EAST, NORTH, radius, 0.16F * left, 0.15F, 40, 0.0F, HunterColors.MINT, left);
	}

	private static <R extends GeoRenderState> void trails(RenderPassInfo<R> pass, BiConsumer<GeoBone, PerBoneRender<R>> consumer, Moment moment, float start, float end) {
		float time = moment.time;
		if (time < start || time > end + TRAIL_FADE) {
			return;
		}
		for (String side : new String[]{"left_claw_", "right_claw_"}) {
			for (int i = 0; i < CLAWS; i++) {
				ClawTrail trail = moment.memory.trails.computeIfAbsent(side + i, key -> new ClawTrail(HunterColors.CYAN, HunterColors.MINT));
				on(pass, consumer, side + i, (light, halo, bone) -> {
					if (time <= end) {
						trail.record(time, new Vector3f[]{tip(bone, CLAW_LENGTH)});
					}
					trail.draw(light, time);
				});
			}
		}
	}

	private static void stars(LightShapes light, Matrix4f bone, float age) {
		Vector3f crown = bone.transformPosition(0.0F, 15.5F * PIXEL, 0.0F, new Vector3f());
		for (int i = 0; i < 4; i++) {
			float angle = age * 0.31F + i * Mth.HALF_PI;
			Vector3f at = new Vector3f(Mth.cos(angle) * 0.88F, 0.09F * Mth.sin(2.0F * angle), Mth.sin(angle) * 0.82F).add(crown);
			light.cube(false, at, 0.12F, Mth.HALF_PI / 2.0F, i % 2 == 0 ? HunterColors.MINT : HunterColors.GOLD, 1.0F);
		}
	}

	private static float smooth(float value, float from, float to) {
		return (float) Mth.smoothstep(Mth.clamp((value - from) / (to - from), 0.0F, 1.0F));
	}
}
