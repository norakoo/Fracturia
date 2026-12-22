package com.norako.fracturia.client.screen.firmament.dimension;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.client.ui.UiAnimation;
import com.norako.fracturia.client.ui.UiRect;
import com.norako.fracturia.client.ui.UiSounds;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2fStack;

/**
 * La fracture en bas à droite de l'onglet Dimensions : une faille qui palpite, et qui s'ouvre un
 * peu au survol. Elle mènera aux neuf dimensions de Fracturia.
 *
 * <p>Sprites de l'atlas GUI : {@code sprites/firmament/fracture.png} (la faille) et
 * {@code fracture_glow.png} (sa lueur), 28 x 44 pixels, affichés une fois et demie plus grands.
 */
public class FractureButton extends AbstractButton {
	public static final int WIDTH = 42;
	public static final int HEIGHT = 66;
	private static final Identifier FRACTURE = Fracturia.id("firmament/fracture");
	private static final Identifier FRACTURE_GLOW = Fracturia.id("firmament/fracture_glow");
	private static final float HOVER_SPEED = 10.0f;

	private final Runnable action;
	private final UiAnimation.FrameClock clock = new UiAnimation.FrameClock();
	private float hover;
	private float time;

	public FractureButton(UiRect rect, Component message, Runnable action) {
		super(rect.x(), rect.y(), rect.width(), rect.height(), message);
		this.action = action;
	}

	@Override
	public void onPress(InputWithModifiers input) {
		action.run();
	}

	@Override
	protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		float dt = clock.tick();
		time += dt;
		// Le survol compte même tant que la fracture est inactive : elle réagit, et l'infobulle s'affiche.
		hover = UiAnimation.approach(hover, isHovered() ? 1.0f : 0.0f, HOVER_SPEED, dt);

		float pulse = 0.5f + 0.5f * Mth.sin(time * 2.4f);
		float glow = 0.45f + 0.3f * pulse + 0.25f * hover;
		// Au survol, la faille s'élargit un peu et tremble très légèrement.
		float scaleX = 1.0f + 0.12f * hover + 0.03f * pulse;
		float shake = hover * Mth.sin(time * 40.0f) * 0.6f;

		Matrix3x2fStack pose = graphics.pose();
		pose.pushMatrix();
		pose.translate(getX() + getWidth() / 2.0f + shake, getY() + getHeight() / 2.0f);
		pose.scale(scaleX, 1.0f);
		pose.translate(-getWidth() / 2.0f, -getHeight() / 2.0f);
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, FRACTURE_GLOW, 0, 0, getWidth(), getHeight(), Math.min(1.0f, glow));
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, FRACTURE, 0, 0, getWidth(), getHeight());
		pose.popMatrix();
	}

	@Override
	public void playDownSound(SoundManager soundManager) {
		UiSounds.play(UiSounds.BUTTON);
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		defaultButtonNarrationText(output);
	}
}
