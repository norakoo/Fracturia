package com.norako.fracturia.client.dimension.sift.entity.trapper;

import com.norako.fracturia.client.dimension.sift.entity.harmonizer.LightShapes;
import net.minecraft.util.ARGB;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.Deque;

/** Par où sont passées les griffes d'une main, pour dessiner la lumière qu'elles laissent. */
public final class ClawTrail {
	/** Durée de vie de la traînée, en ticks. */
	private static final float LIFE = 2.6F;
	private static final float THIN = 0.03F;
	private static final float WIDE = 0.1F;

	/** Les bouts des griffes à un instant donné. */
	private record Mark(float time, Vector3f[] tips) {
	}

	private final Deque<Mark> marks = new ArrayDeque<>();
	private final int oldColor;
	private final int freshColor;
	/** Largeur de la traînée : 1 pour un Trapper. */
	private final float size;

	ClawTrail() {
		this(TrapperColors.VIVID, TrapperColors.PALE);
	}

	public ClawTrail(int oldColor, int freshColor) {
		this(oldColor, freshColor, 1.0F);
	}

	public ClawTrail(int oldColor, int freshColor, float size) {
		this.oldColor = oldColor;
		this.freshColor = freshColor;
		this.size = size;
	}

	public void record(float time, Vector3f[] tips) {
		if (!marks.isEmpty() && time < marks.getLast().time) {
			marks.clear();
		}
		marks.addLast(new Mark(time, tips));
		forget(time);
	}

	private void forget(float time) {
		while (!marks.isEmpty() && time - marks.getFirst().time > LIFE) {
			marks.removeFirst();
		}
	}

	/** La traînée est large et pâle près de la griffe, fine et vive au bout. */
	public void draw(LightShapes light, float time) {
		forget(time);
		Mark before = null;
		for (Mark mark : marks) {
			if (before != null) {
				float fresh = 1.0F - (time - (before.time + mark.time) / 2.0F) / LIFE;
				int color = ARGB.srgbLerp(fresh * fresh, ARGB.opaque(oldColor), ARGB.opaque(freshColor));
				for (int claw = 0; claw < mark.tips.length; claw++) {
					light.rod(true, before.tips[claw], mark.tips[claw], size * (THIN + (WIDE - THIN) * fresh), color, 0.95F * fresh);
				}
			}
			before = mark;
		}
	}
}
