package com.norako.fracturia.client.dimension.sift.entity.humbler_imago;

import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.client.dimension.sift.entity.harmonizer.LightShapes;
import com.norako.fracturia.dimension.sift.entity.humbler_imago.ImagoBolt;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Dessine un boulet de braise ou un éclair jaune de tourelle, avec la traînée qu'il laisse. */
public final class ImagoBoltRenderer extends EntityRenderer<ImagoBolt, ImagoBoltRenderer.State> {
	private static final int TRAIL = 6;
	private static final float TRAIL_DELAY = 0.55F;

	public ImagoBoltRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(ImagoBolt bolt, State state, float partialTick) {
		super.extractRenderState(bolt, state, partialTick);
		state.age = bolt.tickCount + partialTick;
		state.velocity = bolt.getDeltaMovement();
		state.ember = bolt.isEmber();
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		LightShapes shapes = new LightShapes();
		LightShapes halo = new LightShapes();
		Vector3f heart = new Vector3f(0.0F, state.boundingBoxHeight / 2.0F, 0.0F);
		float spin = state.age * 0.6F;
		if (state.ember) {
			shapes.cube(false, heart, 0.85F, spin, ImagoColors.EMBER_CRUST, 1.0F);
			shapes.cube(false, heart, 0.78F, spin + 0.8F, ImagoColors.EMBER_HEART, 1.0F);
			halo.ball(heart, 1.0F, ImagoColors.FIRE[2], 0.4F);
		} else {
			shapes.cube(false, heart, 0.45F, spin, ImagoColors.YELLOW, 1.0F);
			shapes.cube(false, heart, 0.4F, spin + 0.8F, ImagoColors.PALE_YELLOW, 1.0F);
			halo.ball(heart, 0.62F, ImagoColors.YELLOW, 0.5F);
		}
		for (int i = 1; i <= TRAIL && i * TRAIL_DELAY < state.age; i++) {
			trail(shapes, state, heart, i);
		}
		shapes.submit(poseStack, collector);
		halo.submit(poseStack, collector.order(1));
		super.submit(state, poseStack, collector, camera);
	}

	/** Un éclat là où il se trouvait un peu plus tôt. */
	private static void trail(LightShapes shapes, State state, Vector3f heart, int index) {
		float delay = index * TRAIL_DELAY;
		float fallen = state.ember ? (float) ImagoBolt.GRAVITY * delay * delay * 0.5F : 0.0F;
		Vector3f at = state.velocity.scale(-delay).toVector3f().add(heart).sub(0.0F, fallen, 0.0F);
		float left = 1.0F - index / (TRAIL + 1.0F);
		int color = state.ember ? ImagoColors.FIRE[Math.min(3, 1 + index / 2)] : index < 2 ? ImagoColors.PALE_YELLOW : ImagoColors.YELLOW;
		shapes.cube(false, at, (state.ember ? 0.62F : 0.36F) * left, index * 1.3F + state.age * 0.3F, color, 0.3F + 0.6F * left);
	}

	/** Ce qu'il faut savoir d'un projectile pour le dessiner. */
	public static final class State extends EntityRenderState {
		private float age;
		private Vec3 velocity = Vec3.ZERO;
		private boolean ember;
	}
}
