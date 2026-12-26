package com.norako.fracturia.client.dimension.sift.entity.humbler_burrower;

import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.client.dimension.sift.entity.harmonizer.LightShapes;
import com.norako.fracturia.dimension.sift.entity.humbler_burrower.PoisonClod;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Dessine une motte de poison en vol : de la terre qui suinte, un halo, et des gouttes derrière elle. */
public final class PoisonClodRenderer extends EntityRenderer<PoisonClod, PoisonClodRenderer.State> {
	private static final int DROPS = 9;
	/** Retard de chaque goutte sur la précédente, en ticks. */
	private static final float DROP_DELAY = 0.8F;

	public PoisonClodRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(PoisonClod clod, State state, float partialTick) {
		super.extractRenderState(clod, state, partialTick);
		state.age = clod.tickCount + partialTick;
		state.velocity = clod.getDeltaMovement();
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		LightShapes shapes = new LightShapes();
		Vector3f heart = new Vector3f(0.0F, state.boundingBoxHeight / 2.0F, 0.0F);
		float spin = state.age * 0.4F;
		// Deux cubes de tailles proches, tournés autrement : le poison perce entre les morceaux de terre
		shapes.cube(false, heart, 0.42F, spin, PoisonColors.SOIL, 1.0F);
		shapes.cube(false, heart, 0.4F, spin + 0.8F, PoisonColors.MOSS, 1.0F);
		shapes.cube(false, heart, 0.39F, -spin + 1.9F, PoisonColors.PALE, 1.0F);
		for (int i = 1; i <= DROPS && i * DROP_DELAY < state.age; i++) {
			drop(shapes, state, heart, i);
		}
		shapes.submit(poseStack, collector);
		LightShapes halo = new LightShapes();
		halo.ball(heart, 0.48F, PoisonColors.GREEN, 0.35F);
		halo.submit(poseStack, collector.order(1));
		super.submit(state, poseStack, collector, camera);
	}

	/** Une goutte là où la motte se trouvait un peu plus tôt. */
	private static void drop(LightShapes shapes, State state, Vector3f heart, int index) {
		float delay = index * DROP_DELAY;
		float fallen = (float) PoisonClod.GRAVITY * delay * delay * 0.5F;
		Vector3f at = state.velocity.scale(-delay).toVector3f().add(heart).add(scatter(index, 0), scatter(index, 1) - fallen, scatter(index, 2));
		shapes.cube(false, at, 0.24F * (1.0F - index / (DROPS + 1.0F)), index * 1.3F, index % 3 == 0 ? PoisonColors.PALE : PoisonColors.GREEN, 0.9F);
	}

	private static float scatter(int index, int axis) {
		return 0.12F * Mth.sin(index * 12.9F + axis * 4.1F);
	}

	/** Ce qu'il faut savoir d'une motte pour la dessiner. */
	public static final class State extends EntityRenderState {
		private float age;
		private Vec3 velocity = Vec3.ZERO;
	}
}
