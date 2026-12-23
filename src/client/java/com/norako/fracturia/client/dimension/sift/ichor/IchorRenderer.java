package com.norako.fracturia.client.dimension.sift.ichor;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.registry.FracturiaFluids;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandler;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.block.FluidRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

/**
 * Dessine l'ichor : le jeu répéterait la même image sur chaque bloc, ici un seul grand motif couvre 16 × 16 blocs.
 */
public final class IchorRenderer implements FluidRenderHandler {
	private static final float BLOCKS = 16.0F;

	private IchorRenderer() {
	}

	public static void register() {
		FluidRenderingRegistry.register(FracturiaFluids.ICHOR, FracturiaFluids.FLOWING_ICHOR,
			new FluidModel.Unbaked(new Material(Fracturia.id("block/sift/ichor_still")), new Material(Fracturia.id("block/sift/ichor_flow")), null, null),
			new IchorRenderer());
	}

	@Override
	public void renderFluid(FluidRenderer renderer, BlockPos pos, BlockAndTintGetter level, FluidRenderer.Output output, BlockState blockState,
			FluidState fluidState) {
		TextureAtlasSprite still = renderer.fluidModels.get(fluidState).stillMaterial().sprite();
		FluidRenderHandler.super.renderFluid(renderer, pos, level, layer -> new WideSurface(output.getBuilder(layer), still), blockState, fluidState);
	}

	/** Remplace les coordonnées de texture de la surface calme par la place du sommet dans sa section de 16 blocs. */
	private record WideSurface(VertexConsumer target, TextureAtlasSprite still) implements VertexConsumer {
		@Override
		public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float normalX, float normalY, float normalZ) {
			boolean calm = u >= still.getU0() && u <= still.getU1() && v >= still.getV0() && v <= still.getV1();
			target.addVertex(x, y, z, color, calm ? still.getU(x / BLOCKS) : u, calm ? still.getV(z / BLOCKS) : v, overlay, light, normalX, normalY, normalZ);
		}

		@Override
		public VertexConsumer addVertex(float x, float y, float z) {
			target.addVertex(x, y, z);
			return this;
		}

		@Override
		public VertexConsumer setColor(int red, int green, int blue, int alpha) {
			target.setColor(red, green, blue, alpha);
			return this;
		}

		@Override
		public VertexConsumer setColor(int color) {
			target.setColor(color);
			return this;
		}

		@Override
		public VertexConsumer setUv(float u, float v) {
			target.setUv(u, v);
			return this;
		}

		@Override
		public VertexConsumer setUv1(int u, int v) {
			target.setUv1(u, v);
			return this;
		}

		@Override
		public VertexConsumer setUv2(int u, int v) {
			target.setUv2(u, v);
			return this;
		}

		@Override
		public VertexConsumer setUv3(float u, float v) {
			target.setUv3(u, v);
			return this;
		}

		@Override
		public VertexConsumer setNormal(float x, float y, float z) {
			target.setNormal(x, y, z);
			return this;
		}

		@Override
		public VertexConsumer setLineWidth(float width) {
			target.setLineWidth(width);
			return this;
		}
	}
}
