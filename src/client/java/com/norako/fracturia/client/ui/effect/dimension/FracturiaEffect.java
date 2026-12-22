package com.norako.fracturia.client.ui.effect.dimension;

import com.norako.fracturia.client.screen.death.DeathRift;
import com.norako.fracturia.client.screen.death.WarpStars;
import com.norako.fracturia.client.ui.effect.breach.Breach;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;

/** Fracturia : la fracture violette, la traversée de l'espace et le flash violet. */
final class FracturiaEffect extends DimensionEffect {
	private static final int SPACE_TOP = 0x05020C;
	private static final int SPACE_BOTTOM = 0x150828;
	private final WarpStars stars = new WarpStars();

	FracturiaEffect() {
		super("ui.firmament.fracture_crack", "ui.firmament.fracture_enter", "ui.firmament.fracture_enter",
			"ui.firmament.fracture_exit", "ui.advancement.rift_open", "ui.advancement.rift_close");
	}

	@Override
	public Breach newBreach() {
		return new DeathRift();
	}

	@Override
	public int tintTop() {
		return 0x12041F;
	}

	@Override
	public int tintBottom() {
		return 0x2A0838;
	}

	@Override
	public void tickPassage(float dt, float progress) {
		stars.tick(dt, 1.0f + 2.5f * progress);
	}

	@Override
	public void extractPassage(GuiGraphicsExtractor graphics, int width, int height, float alpha, float progress, float time) {
		graphics.fillGradient(0, 0, width, height, ARGB.color(alpha, SPACE_TOP), ARGB.color(alpha, SPACE_BOTTOM));
		stars.extract(graphics, width, height, alpha, 0.02f + 0.08f * progress);
	}

	@Override
	public void extractFlash(GuiGraphicsExtractor graphics, int width, int height, float strength, float lineY, float time) {
		veil(graphics, width, height, strength, lineY, 0xB58CFF, 0xF0E6FF);
	}
}
