package com.norako.fracturia.client.dimension.sift.sky;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.commands.RenderPassDescriptor;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.registry.FracturiaDimensions;
import com.norako.fracturia.registry.FracturiaEnvironmentAttributes;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.fabricmc.fabric.api.client.rendering.v1.level.AbstractLevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.world.attribute.EnvironmentAttributeProbe;
import net.minecraft.world.level.material.FogType;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * Ciel du Sift : voiles irisés, aurores et brume au fond des gouffres. Leurs couleurs et leur force viennent
 * de la marée en cours (data/fracturia/timeline/sift_tides.json).
 */
public final class SiftSky {
	/** Hauteur où la brume commence, et épaisseur sur laquelle elle devient dense. */
	private static final float MIST_TOP = 46.0F;
	private static final float MIST_THICKNESS = 46.0F;
	private static final float INVISIBLE = 0.004F;

	private static final RenderStateDataKey<Ambience> AMBIENCE = RenderStateDataKey.create(() -> "Fracturia Sift ambience");

	private static final RenderPipeline AURORA = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
		.withLocation(Fracturia.id("pipeline/sift_aurora"))
		.withVertexShader(Fracturia.id("core/sift_ray"))
		.withFragmentShader(Fracturia.id("core/sift_aurora"))
		.withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
		.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA))
		.build());
	private static final RenderPipeline MIST = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
		.withLocation(Fracturia.id("pipeline/sift_mist"))
		.withVertexShader(Fracturia.id("core/sift_ray"))
		.withFragmentShader(Fracturia.id("core/sift_mist"))
		.withBindGroupLayout(BindGroupLayouts.IN_SAMPLER)
		.withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
		.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
		.build());

	private SiftSky() {
	}

	public static void register() {
		LevelRenderEvents.END_EXTRACTION.register(SiftSky::extract);
		LevelRenderEvents.BEFORE_RENDER_PASS.register(SiftSky::renderAurora);
		LevelRenderEvents.END_MAIN.register(SiftSky::renderMist);
	}

	/** Lit les réglages d'ambiance à l'endroit de la caméra. */
	private static void extract(LevelExtractionContext context) {
		LevelRenderState state = context.levelState();
		EnvironmentAttributeProbe probe = context.camera().attributeProbe();
		float partialTick = context.deltaTracker().getGameTimeDeltaPartialTick(false);
		state.setData(AMBIENCE, new Ambience(
			probe.getValue(FracturiaEnvironmentAttributes.AURORA_BRIGHTNESS, partialTick),
			new Vector4f(probe.getValue(FracturiaEnvironmentAttributes.VEIL_COLOR, partialTick)),
			new Vector4f(probe.getValue(FracturiaEnvironmentAttributes.CHASM_MIST_COLOR, partialTick)),
			context.level().getBiome(context.camera().blockPosition()).is(Fracturia.id("lullaby_hills"))));

		if (context.level().dimension() == FracturiaDimensions.THE_SIFT) {
			SkyRenderState sky = state.skyRenderState;
			// Ni soleil ni lune : ce réglage ne sert qu'à leur opacité.
			sky.rainBrightness = 0.0F;
			// Pas de disque noir sous l'horizon : on le verrait depuis les vallées et les gouffres.
			sky.shouldRenderDarkDisc = false;
		}
	}

	/** Juste après le ciel du jeu, avant le terrain. */
	private static void renderAurora(AbstractLevelRenderContext context) {
		Ambience ambience = context.levelState().getData(AMBIENCE);
		if (ambience == null || ambience.aurora < INVISIBLE && ambience.veil.w < INVISIBLE || !canSeeFar(context)) {
			return;
		}
		draw("Sift aurora", context, AURORA, ambience.veil, new Vector3f(ambience.aurora, 0.0F, 0.0F), false);
	}

	/** Après tout le reste : la brume a besoin de savoir à quelle distance est chaque point du décor. */
	private static void renderMist(AbstractLevelRenderContext context) {
		Ambience ambience = context.levelState().getData(AMBIENCE);
		if (ambience == null || ambience.mist.w < INVISIBLE || !canSeeFar(context)) {
			return;
		}
		draw("Sift mist", context, MIST, ambience.mist, new Vector3f(ambience.hall ? -10.0F : MIST_TOP, MIST_THICKNESS, 0.0F), true);
	}

	/** Faux dans un liquide, dans la neige poudreuse, ou avec Cécité et Obscurité. */
	private static boolean canSeeFar(AbstractLevelRenderContext context) {
		FogType fog = context.levelState().cameraRenderState.fogType;
		return (fog == FogType.NONE || fog == FogType.ATMOSPHERIC) && !context.levelState().cameraRenderState.entityRenderState.doesMobEffectBlockSky;
	}

	private static void draw(String label, AbstractLevelRenderContext context, RenderPipeline pipeline, Vector4f color, Vector3f settings, boolean readDepth) {
		RenderTarget target = context.gameRenderer().mainRenderTarget();
		GpuBufferSlice transforms = RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrixCopy(), color, settings, new Matrix4f());
		RenderPassDescriptor descriptor = RenderPassDescriptor.builder(() -> label).withColorAttachment(target.getColorTextureView()).build();
		try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(descriptor)) {
			pass.setPipeline(RenderSystem.getCompiledPipeline(pipeline));
			RenderSystem.bindDefaultUniforms(pass);
			pass.setUniform("DynamicTransforms", transforms);
			if (readDepth) {
				pass.setUniform("InSampler", target.getDepthTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
			}
			pass.draw(3, 1, 0, 0);
		}
	}

	private record Ambience(float aurora, Vector4f veil, Vector4f mist, boolean hall) {
	}
}
