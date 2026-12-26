package com.norako.fracturia.client.dimension.sift.knockdown;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.dimension.sift.knockdown.Knockdown;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2f;
import org.jspecify.annotations.Nullable;

/**
 * L'interface d'un joueur assommé. Elle disparaît quand ses yeux se ferment, puis revient peu à peu, floue, dédoublée
 * et flottante, le temps qu'il reprenne ses esprits. Pendant ce temps, elle est dessinée dans une image à part, que
 * l'on pose ensuite à l'écran.
 */
public final class KnockdownHud {
	private static final RenderPipeline PIPELINE = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
		.withLocation(Fracturia.id("pipeline/dazed_hud"))
		.withFragmentShader(Fracturia.id("core/dazed_hud"))
		.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA))
		.build());

	/** À chaque instant depuis que la tête a touché le sol : opacité, puis flou, de 0 à 1. Entre deux, on glisse de l'un à l'autre. */
	private static final float[][] SENSES = {{-1.0F, 1.0F, 0.0F}, {1.0F, 0.0F, 1.0F}, {13.0F, 0.0F, 1.0F}, {21.0F, 0.5F, 0.85F},
		{26.0F, 0.35F, 0.95F}, {36.0F, 0.75F, 0.6F}, {48.0F, 0.95F, 0.2F}, {57.0F, 1.0F, 0.0F}};
	/** Balancement quand tout est flou, en part de la hauteur de l'écran, puis en degrés. */
	private static final float SWAY = 0.03F;
	private static final float TILT = 2.2F;

	private static @Nullable TextureTarget target;
	/** Vrai entre begin et end. */
	private static boolean open;

	/** Marque le début de l'interface parmi tout ce qui est dessiné à l'écran. Ne dessine rien. */
	private record Start(ScreenRectangle bounds) implements GuiElementRenderState {
		@Override
		public void buildVertices(VertexConsumer consumer) {
		}

		@Override
		public RenderPipeline pipeline() {
			return PIPELINE;
		}

		@Override
		public TextureSetup textureSetup() {
			return TextureSetup.noTexture();
		}

		@Override
		public @Nullable ScreenRectangle scissorArea() {
			return null;
		}
	}

	private KnockdownHud() {
	}

	/** Charger cette classe suffit : PIPELINE est ainsi inscrit avant que le jeu ne prépare ses effets. */
	public static void register() {
	}

	/** Temps depuis que la tête a touché le sol. */
	private static float daze(float partialTick) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player == null || !minecraft.options.getCameraType().isFirstPerson()) {
			return Float.NEGATIVE_INFINITY;
		}
		float ticks = Knockdown.ticks(minecraft.player, partialTick);
		return ticks == Knockdown.STANDING ? Float.NEGATIVE_INFINITY : ticks - Knockdown.LANDING;
	}

	/** Si le joueur est assommé, ce qui est dessiné après cet appel, et jusqu'à end, fait partie de l'interface. */
	public static void begin(GuiGraphicsExtractor graphics, float partialTick) {
		if (daze(partialTick) < SENSES[0][0]) {
			return;
		}
		open = true;
		graphics.nextStratum();
		state().addGuiElement(new Start(new ScreenRectangle(0, 0, graphics.guiWidth(), graphics.guiHeight())));
		graphics.nextStratum();
	}

	public static void end(GuiGraphicsExtractor graphics, float partialTick) {
		if (!open) {
			return;
		}
		open = false;
		float ticks = daze(partialTick);
		float opacity = sense(ticks, 1);
		float blur = sense(ticks, 2);
		int width = graphics.guiWidth();
		int height = graphics.guiHeight();
		// Suit l'option « Effets de distorsion » : à 0 %, l'interface revient sans bouger
		float motion = blur * Minecraft.getInstance().options.screenEffectScale().get().floatValue();
		Matrix3x2f pose = new Matrix3x2f()
			.translate(width / 2.0F + motion * SWAY * height * Mth.sin(ticks * 0.21F), height / 2.0F + motion * SWAY * 0.7F * height * Mth.sin(ticks * 0.33F + 1.0F))
			.rotate(motion * TILT * Mth.DEG_TO_RAD * Mth.sin(ticks * 0.17F + 0.5F))
			.scale(1.0F + 0.03F * motion)
			.translate(-width / 2.0F, -height / 2.0F);
		TextureSetup texture = TextureSetup.singleTexture(screen().getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
		graphics.nextStratum();
		// La couleur ne sert qu'à transmettre l'opacité et le flou à l'effet
		state().addGuiElement(new BlitRenderState(PIPELINE, texture, pose, 0, 0, width, height, 0.0F, 1.0F, 1.0F, 0.0F,
			ARGB.colorFromFloat(opacity, blur, 0.0F, 0.0F), null));
		graphics.nextStratum();
	}

	private static GuiRenderState state() {
		return Minecraft.getInstance().gameRenderer.gameRenderState().guiRenderState;
	}

	/** L'image où l'interface est dessinée, de la taille de la fenêtre. */
	private static TextureTarget screen() {
		RenderTarget main = Minecraft.getInstance().gameRenderer.mainRenderTarget();
		if (target == null) {
			target = new TextureTarget("Fracturia dazed HUD", main.width, main.height, GpuFormat.RGBA8_UNORM, GpuFormat.D32_FLOAT);
		} else if (target.width != main.width || target.height != main.height) {
			target.resize(main.width, main.height);
		}
		return target;
	}

	public static @Nullable RenderTarget target() {
		return target;
	}

	public static boolean isStart(GuiElementRenderState element) {
		return element instanceof Start;
	}

	public static boolean isEnd(GuiElementRenderState element) {
		return element instanceof BlitRenderState && element.pipeline() == PIPELINE;
	}

	private static float sense(float ticks, int column) {
		for (int i = 1; i < SENSES.length; i++) {
			if (ticks < SENSES[i][0]) {
				float progress = (ticks - SENSES[i - 1][0]) / (SENSES[i][0] - SENSES[i - 1][0]);
				return Mth.lerp(KnockdownView.ease(progress), SENSES[i - 1][column], SENSES[i][column]);
			}
		}
		return SENSES[SENSES.length - 1][column];
	}
}
