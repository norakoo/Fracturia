package com.norako.fracturia.client.dimension.sift.entity.monarch;

import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.client.dimension.sift.entity.harmonizer.LightShapes;
import com.norako.fracturia.dimension.sift.entity.monarch.Monarch;
import com.norako.fracturia.dimension.sift.entity.monarch.MonarchAction;
import com.norako.fracturia.dimension.sift.entity.monarch.MonarchBody;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * Les lumières autour du Monarch pendant ses actions : sa chute et son impact, son cri, la naissance de son reflet, ses tourbillons,
 * sa mort. Tout se calcule à partir du temps écoulé, en ticks. Les mesures sont en blocs, depuis ses pieds.
 */
record MonarchEffects(MonarchAction action, float ticks, float yaw, boolean spectral) {
	private static final Vector3f EAST = new Vector3f(1.0F, 0.0F, 0.0F);
	private static final Vector3f NORTH = new Vector3f(0.0F, 0.0F, -1.0F);
	private static final int[] MAGIC = {MonarchColors.MINT, MonarchColors.PALE, MonarchColors.CYAN};
	private static final int[] ROCKS = {MonarchColors.SLATE, MonarchColors.DUST, MonarchColors.STONE, MonarchColors.MINT};
	private static final int[] BURST_COLORS = {MonarchColors.MINT, MonarchColors.PALE, MonarchColors.GREEN, MonarchColors.PLUM, MonarchColors.CYAN};
	private static final int LOOSE_FEATHERS = 9;

	// Arrivée
	private static final float FALL = Monarch.FALL;
	private static final float IMPACT = Monarch.IMPACT;
	private static final float OPENING = 44.4F;
	private static final float SPAWN_END = 94.0F;
	private static final float SKY = 28.0F;
	private static final int CRACKS = 11;

	private static final float SCREAM = 19.0F;
	private static final float SEPARATION = 20.0F;
	private static final float BURST = 67.0F;

	static @Nullable MonarchEffects of(MonarchBody monarch, boolean spectral, float partialTick) {
		MonarchAction action = monarch.action();
		return action == MonarchAction.NONE ? null : new MonarchEffects(action, monarch.actionTime(partialTick), monarch.yBodyRot * Mth.DEG_TO_RAD, spectral);
	}

	static float smooth(float value, float from, float to) {
		return (float) Mth.smoothstep(Mth.clamp((value - from) / (to - from), 0.0F, 1.0F));
	}

	/** Toujours le même nombre entre 0 et 1 pour un numéro donné. */
	private static float random(int index) {
		float value = Mth.sin(index * 12.9898F) * 437.585F;
		return value - Mth.floor(value);
	}

	void submit(PoseStack poseStack, SubmitNodeCollector collector) {
		LightShapes solid = new LightShapes();
		LightShapes light = new LightShapes();
		FeatherShapes feathers = new FeatherShapes();
		switch (action) {
			case SPAWN -> arrival(solid, light, feathers);
			case SUMMON -> scream(light);
			case ECHO -> split(solid, light);
			case EMERGE -> rising(solid, 1.0F - smooth(ticks, 30.0F, 44.0F));
			case HEEL_STOMP -> {
				wave(light, ticks - 12.0F, 7.0F, 2.75F, 0.2F, MonarchColors.MINT);
				swirl(solid, smooth(ticks, 13.6F, 16.0F) * (1.0F - smooth(ticks, 22.6F, 27.0F)), 2.4F);
			}
			case DASH_STRIKE -> tornado(light, smooth(ticks, 19.8F, 21.8F) * (1.0F - smooth(ticks, 29.2F, 32.4F)));
			case HOVER_LOOP -> swirl(solid, smooth(ticks, 20.0F, 23.0F) * (1.0F - smooth(ticks, 39.0F, 44.0F)), 2.7F);
			case CALAMITY_COMBO -> {
				tornado(light, smooth(ticks, 33.6F, 35.6F) * (1.0F - smooth(ticks, 46.2F, 49.4F)));
				slash(solid, light, ticks - 22.0F);
				slash(solid, light, ticks - 57.0F);
			}
			case DEATH -> death(solid, light, feathers);
			default -> {
			}
		}
		solid.submit(poseStack, collector);
		feathers.submit(poseStack, collector);
		light.submit(poseStack, collector.order(1));
	}

	// ---- Arrivée

	private void arrival(LightShapes solid, LightShapes light, FeatherShapes feathers) {
		if (ticks < IMPACT) {
			target(solid, light);
		}
		streak(light);
		if (ticks >= IMPACT) {
			impact(solid, light, feathers);
		}
		float opened = ticks - OPENING;
		if (opened >= 0.0F) {
			Vector3f heart = new Vector3f(0.0F, 3.4F, 0.0F);
			light.ball(heart, 1.6F + 0.34F * opened, MonarchColors.PALE, 0.55F * (1.0F - opened / 6.0F));
			wave(light, opened, 12.0F, 7.5F, 0.38F, MonarchColors.MINT);
			wave(light, opened - 2.0F, 11.0F, 5.7F, 0.25F, MonarchColors.GOLD);
			burst(solid, heart, opened, 30, 0.3F, 20.0F, 0.2F, MAGIC, 60);
		}
	}

	/** Une cible se resserre au sol pendant qu'une étoile s'allume tout en haut. */
	private void target(LightShapes solid, LightShapes light) {
		float shown = smooth(ticks, 1.0F, 8.0F);
		float blink = 0.5F + 0.5F * Mth.sin(ticks * ticks * 0.085F);
		float radius = 4.1F - 3.0F * smooth(ticks, 2.0F, IMPACT);
		light.ring(new Vector3f(0.0F, 0.03F, 0.0F), EAST, NORTH, radius, 0.06F, 0.12F, 54, 0.0F, MonarchColors.PALE, shown);
		light.ring(new Vector3f(0.0F, 0.02F, 0.0F), EAST, NORTH, 1.1F, 0.05F, 0.08F, 36, 0.0F, MonarchColors.CYAN, shown * (0.4F + 0.6F * blink));
		for (int i = 0; i < 4; i++) {
			float angle = Mth.HALF_PI * i + Mth.PI / 4.0F;
			light.rod(true, onGround(angle, radius, 0.05F), onGround(angle, radius + 0.7F, 0.05F), 0.1F, MonarchColors.PALE, shown);
		}
		for (int i = 0; i < 18; i++) {
			float way = Mth.frac(ticks * 0.075F + random(i));
			solid.cube(false, onGround(Mth.TWO_PI * random(i + 40), 3.2F * Mth.sqrt(random(i + 80)), 2.1F * way * random(i + 120)), 0.1F * Mth.sin(Mth.PI * way) * shown, i, MAGIC[i % 3], 1.0F);
		}
		light.ball(new Vector3f(0.0F, SKY - 2.0F, 0.0F), 0.5F + 0.9F * shown * (0.7F + 0.3F * blink), MonarchColors.PALE, shown);
	}

	/** La traînée de lumière qu'il laisse en tombant comme un missile. */
	private void streak(LightShapes light) {
		float since = ticks - IMPACT;
		float shown = smooth(ticks, FALL - 2.0F, FALL) * (1.0F - smooth(since, 0.4F, 8.4F));
		if (shown <= 0.02F) {
			return;
		}
		float way = Mth.clamp((ticks - FALL) / (IMPACT - FALL), 0.0F, 1.0F);
		float height = SKY * (1.0F - way);
		float left = 1.0F - 0.75F * smooth(since, 0.0F, 8.4F);
		Vector3f from = new Vector3f(0.0F, height + 0.9F, 0.0F);
		Vector3f to = new Vector3f(0.0F, SKY + 4.0F, 0.0F);
		light.rod(true, from, to, 1.9F * left, MonarchColors.CYAN, 0.22F * shown);
		light.rod(true, from, to, 1.06F * left, MonarchColors.MINT, 0.42F * shown);
		light.rod(true, from, to, 0.42F * left, MonarchColors.PALE, 0.9F * shown);
		if (since < 0.0F && ticks >= FALL) {
			for (int i = 0; i < 3; i++) {
				light.ring(new Vector3f(0.0F, height + 1.6F * i, 0.0F), EAST, NORTH, 0.9F + 0.6F * i, 0.07F, 0.15F, 30, 0.0F, MonarchColors.PALE, 0.8F - 0.2F * i);
			}
		}
	}

	private void impact(LightShapes solid, LightShapes light, FeatherShapes feathers) {
		float since = ticks - IMPACT;
		light.ball(new Vector3f(0.0F, 0.75F, 0.0F), 1.6F + 0.6F * since, MonarchColors.PALE, 0.85F * (1.0F - since / 4.4F));
		wave(light, since, 12.4F, 9.4F, 0.56F, MonarchColors.MINT);
		wave(light, since - 1.2F, 12.0F, 7.4F, 0.38F, MonarchColors.CYAN);
		wave(light, since - 2.6F, 11.0F, 5.4F, 0.25F, MonarchColors.GOLD);
		burst(solid, new Vector3f(0.0F, 0.2F, 0.0F), since, 56, 0.47F, 23.0F, 0.4F, ROCKS, 0);
		burst(solid, new Vector3f(0.0F, 0.4F, 0.0F), since, 34, 0.3F, 19.0F, 0.22F, MAGIC, 200);
		dustWall(solid, since);
		float left = 1.0F - smooth(ticks, 56.0F, 88.0F);
		for (int i = 0; i < CRACKS && left > 0.02F; i++) {
			crack(light, i, smooth(since, 0.0F, 2.0F), left);
		}
		looseFeathers(feathers, since);
	}

	/** Un mur de poussière roule vers l'extérieur. */
	private static void dustWall(LightShapes solid, float since) {
		for (int i = 0; i < 26; i++) {
			float way = since / (15.0F + 10.0F * random(i));
			if (way < 1.0F) {
				float away = 0.9F + 5.2F * (1.0F - (float) Math.pow(1.0F - way, 2.4)) * (0.7F + 0.4F * random(i + 30));
				Vector3f at = onGround(Mth.TWO_PI * (i + random(i + 60)) / 26.0F, away, 0.2F + 0.95F * way * random(i + 90));
				solid.cube(false, at, (0.32F + 0.5F * random(i + 120)) * Mth.sin(Mth.PI * (float) Math.pow(way, 0.6)), i + way, ROCKS[i % 3], 1.0F);
			}
		}
	}

	/** Une fissure de lumière part de l'impact en zigzag, puis s'éteint. */
	private void crack(LightShapes light, int index, float grown, float left) {
		float angle = Mth.TWO_PI * (index + 0.5F * random(index)) / CRACKS;
		int steps = 4 + (int) (3.0F * random(index + 50));
		Vector3f from = onGround(angle, 0.3F, 0.04F);
		for (int step = 0; step < (int) (steps * grown); step++) {
			angle += 0.95F * (random(index * 7 + step) - 0.5F);
			Vector3f to = onGround(angle, 0.42F + 0.2F * random(index * 5 + step), 0.0F).add(from);
			light.rod(true, from, to, 0.16F * (1.0F - step / (steps + 1.0F)), step == 0 ? MonarchColors.PALE : MonarchColors.MINT, left * (0.75F + 0.25F * Mth.sin(ticks * 0.45F + index)));
			from = to;
		}
	}

	/** Quelques plumes arrachées par le choc retombent en tournoyant. */
	private void looseFeathers(FeatherShapes feathers, float since) {
		float shown = Math.min(1.0F, since * 0.4F) * (1.0F - smooth(ticks, SPAWN_END - 18.0F, SPAWN_END - 2.0F));
		float time = since / 20.0F;
		for (int i = 0; i < LOOSE_FEATHERS; i++) {
			float angle = Mth.TWO_PI * i / LOOSE_FEATHERS + 0.4F * random(i);
			float sway = Mth.sin(ticks * 0.12F + i * 1.9F);
			float away = 1.9F + 2.75F * (1.0F - (float) Math.exp(-3.0F * time)) * (0.6F + 0.6F * random(i + 10));
			float height = 0.75F + 9.4F * (1.0F - (float) Math.exp(-3.2F * time)) * (0.55F + 0.5F * random(i + 20)) - 1.9F * time * (1.0F + 0.5F * random(i + 30));
			feathers.add(onGround(angle, away, Math.max(0.12F, height)).add(0.35F * sway, 0.0F, 0.0F),
				new Vector3f(1.1F * sway + 0.2F, -0.55F, 0.6F * Mth.cos(ticks * 0.11F + i)), i + 4.0F * time * (float) Math.exp(-2.0F * time), shown);
		}
	}

	// ---- Cri et reflet

	private void scream(LightShapes light) {
		Vector3f head = onGround(yaw + Mth.HALF_PI, 0.4F, 5.0F);
		for (int i = 0; i < 6; i++) {
			float way = (ticks - SCREAM - 0.8F - 4.0F * i) / 11.0F;
			if (way > 0.0F && way < 1.0F) {
				light.ring(new Vector3f(head).sub(0.0F, 0.3F * way, 0.0F), EAST, NORTH, 0.4F + 5.2F * way, 0.2F * (1.0F - way), 0.14F, 50, 0.0F,
					ARGB.srgbLerp(way, ARGB.opaque(MonarchColors.PALE), ARGB.opaque(MonarchColors.CYAN)), 0.75F * (1.0F - way));
			}
		}
	}

	private void split(LightShapes solid, LightShapes light) {
		Vector3f heart = new Vector3f(0.0F, 3.2F, 0.0F);
		float gathering = smooth(ticks, 4.0F, 14.0F) * (1.0F - smooth(ticks, SEPARATION, SEPARATION + 2.0F));
		for (int i = 0; i < 18 && gathering > 0.0F; i++) {
			float way = Mth.frac(ticks * 0.09F + random(i));
			float away = 2.5F * (1.0F - way);
			Vector3f at = onGround(Mth.TWO_PI * random(i + 20), away, 2.0F * away * (random(i + 40) - 0.5F)).add(heart);
			solid.cube(false, at, 0.16F * way * gathering, i, MAGIC[i % 3], 1.0F);
		}
		float since = ticks - SEPARATION;
		if (since >= 0.0F) {
			light.ball(heart, 1.4F + 0.34F * since, MonarchColors.PALE, 0.75F * (1.0F - since / 5.0F));
			wave(light, since, 9.0F, 5.0F, 0.25F, MonarchColors.CYAN);
		}
	}

	/** Des éclats montent tout autour du reflet. */
	private void rising(LightShapes solid, float shown) {
		for (int i = 0; i < 14; i++) {
			float way = Mth.frac(ticks * (0.025F + 0.02F * random(i)) + random(i + 20));
			Vector3f at = onGround(Mth.TWO_PI * random(i + 40), 0.5F + random(i + 60), 5.2F * way);
			solid.cube(false, at, 0.14F * Mth.sin(Mth.PI * way) * shown, i + way * 3.0F, MAGIC[i % 3], 1.0F);
		}
	}

	// ---- Attaques

	/** Des lames de lumière en spirale autour de lui. */
	private void tornado(LightShapes light, float shown) {
		if (shown <= 0.02F) {
			return;
		}
		for (int level = 0; level < 4; level++) {
			float height = 0.6F + 1.06F * level;
			float radius = 2.1F * (0.82F + 0.1F * level);
			for (int i = 0; i < 11; i++) {
				float angle = ticks * 0.95F - level * 1.6F - i * 0.17F;
				float left = 1.0F - i / 11.0F;
				light.rod(true, onGround(angle, radius, height), onGround(angle - 0.18F, radius, height + 0.04F), 0.19F * left * shown,
					ARGB.srgbLerp(left, ARGB.opaque(MonarchColors.GREEN), ARGB.opaque(MonarchColors.PALE)), 0.75F * left * shown);
			}
		}
	}

	/** De la poussière et de la magie tournent au ras du sol. */
	private void swirl(LightShapes solid, float shown, float radius) {
		for (int i = 0; i < 26 && shown > 0.02F; i++) {
			Vector3f at = onGround(Mth.TWO_PI * i / 26.0F + ticks * 0.75F, radius + random(i), 0.12F + 1.4F * random(i + 30) * shown);
			solid.cube(false, at, 0.18F * shown * (0.5F + random(i + 60)), i, i % 3 == 0 ? MonarchColors.DUST : MAGIC[i % 3 - 1], 1.0F);
		}
	}

	/** Le choc de ses plumes contre le sol, devant lui. */
	private void slash(LightShapes solid, LightShapes light, float since) {
		if (since < 0.0F || since > 14.0F) {
			return;
		}
		Vector3f front = onGround(yaw + Mth.HALF_PI, 2.9F, 0.06F);
		float left = 1.0F - since / 6.5F;
		if (left > 0.0F) {
			light.ring(front, EAST, NORTH, 2.5F * (1.0F - left * left), 0.21F * left, 0.17F, 40, 0.0F, MonarchColors.MINT, 0.85F * left);
		}
		burst(solid, front, since, 24, 0.17F, 11.0F, 0.22F, ROCKS, 300);
	}

	// ---- Mort

	private void death(LightShapes solid, LightShapes light, FeatherShapes feathers) {
		if (spectral) {
			rising(solid, smooth(ticks, 4.0F, 14.0F) * (1.0F - smooth(ticks, 58.0F, 74.0F)));
			return;
		}
		Vector3f heart = new Vector3f(0.0F, 3.1F, 0.0F);
		float leaking = smooth(ticks, 50.0F, 62.0F) * (1.0F - smooth(ticks, BURST, BURST + 1.0F));
		for (int i = 0; i < 14 && leaking > 0.0F; i++) {
			// Sa lumière s'échappe par les fissures
			Vector3f way = onGround(Mth.TWO_PI * random(i), 1.0F, 0.9F - 1.5F * random(i + 20));
			light.rod(true, new Vector3f(way).mul(0.5F).add(heart), new Vector3f(way).mul(0.5F + (1.25F + 2.9F * random(i + 40)) * leaking).add(heart), 0.15F * leaking, MonarchColors.PALE, 0.55F * leaking);
		}
		light.ball(heart, 1.9F * leaking, MonarchColors.PALE, 0.55F * leaking);
		float since = ticks - BURST;
		if (since < 0.0F) {
			return;
		}
		light.ball(heart, 2.1F + 0.4F * since, MonarchColors.WHITE, 0.95F * (1.0F - since / 7.0F));
		wave(light, since, 12.0F, 6.9F, 0.38F, MonarchColors.MINT);
		wave(light, since - 2.8F, 11.0F, 5.4F, 0.25F, MonarchColors.CYAN);
		burst(solid, heart, since, 60, 0.33F, 25.0F, 0.26F, BURST_COLORS, 100);
		float time = since / 20.0F;
		float thrown = 1.0F - (float) Math.exp(-time / 0.35F);
		for (int i = 0; i < LOOSE_FEATHERS; i++) {
			float height = 3.1F + 2.1F * thrown * (0.4F + random(i + 10)) - 1.7F * Math.max(0.0F, time - 0.25F) * (0.7F + 0.6F * random(i + 20));
			feathers.add(onGround(Mth.TWO_PI * i / LOOSE_FEATHERS + random(i), 3.2F * thrown, height),
				new Vector3f(Mth.sin(time * 3.0F + i), 0.9F * Mth.cos(time * 2.0F + i) + 0.2F, Mth.cos(time * 2.5F + i)), 3.5F * time + i, 1.1F * (1.0F - smooth(since, 17.0F, 25.0F)));
		}
	}

	// ---- Formes communes

	/** Un point à cet angle et à cette distance de lui. */
	private static Vector3f onGround(float angle, float away, float height) {
		return new Vector3f(Mth.cos(angle) * away, height, Mth.sin(angle) * away);
	}

	/** Un anneau de lumière qui s'élargit au ras du sol. */
	private static void wave(LightShapes light, float since, float life, float radius, float height, int color) {
		if (since < 0.0F || since >= life) {
			return;
		}
		float left = 1.0F - since / life;
		light.ring(new Vector3f(0.0F, 0.04F, 0.0F), EAST, NORTH, radius * (1.0F - left * left), height * left, 0.1F + 0.09F * left, 46, 0.0F, color, 0.85F * left);
	}

	/** Une gerbe d'éclats, qui retombent et disparaissent. La vitesse est en blocs par tick. */
	private static void burst(LightShapes solid, Vector3f from, float since, int count, float speed, float life, float size, int[] colors, int seed) {
		if (since < 0.0F || since >= life) {
			return;
		}
		for (int i = 0; i < count; i++) {
			int number = seed + i * 5;
			float age = since / life / (0.6F + 0.4F * random(number));
			if (age < 1.0F) {
				float away = speed * (0.35F + 0.65F * random(number + 1)) * since;
				float rise = speed * (0.3F + 0.9F * random(number + 2)) * since - 0.014F * since * since;
				Vector3f at = onGround(Mth.TWO_PI * random(number + 3), away, 0.0F).add(from);
				at.y = Math.max(0.06F, from.y + rise);
				solid.cube(false, at, size * (1.0F - age) * (0.6F + 0.8F * random(number + 4)), since * 0.3F * random(number + 1) + i, colors[i % colors.length], 1.0F);
			}
		}
	}
}
