package com.norako.fracturia.client.dimension.sift.entity.humbler_grub;

import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.client.dimension.sift.entity.harmonizer.LightShapes;
import com.norako.fracturia.dimension.sift.entity.humbler_grub.AcidSpit;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Dessine l'acide en vol : un cœur clair, une enveloppe verte, un halo, et des gouttes qui traînent derrière. */
public final class AcidSpitRenderer extends EntityRenderer<AcidSpit, AcidSpitRenderer.State> {
	private static final int DROPS = 12;
	/** Retard de chaque goutte sur la précédente, en ticks. */
	private static final float DROP_DELAY = 0.44F;

	public AcidSpitRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(AcidSpit acid, State state, float partialTick) {
		super.extractRenderState(acid, state, partialTick);
		state.age = acid.tickCount + partialTick;
		state.velocity = acid.getDeltaMovement();
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		LightShapes shapes = new LightShapes();
		Vector3f heart = new Vector3f(0.0F, state.boundingBoxHeight / 2.0F, 0.0F);
		float spin = state.age * 0.45F;
		shapes.cube(false, heart, 0.21F, -spin, AcidColors.PALE, 1.0F);
		shapes.cube(false, heart, 0.29F, spin, AcidColors.ACID, 0.8F);
		shapes.cube(false, heart, 0.35F, spin + 0.5F, AcidColors.GREEN, 0.5F);
		for (int i = 1; i <= DROPS; i++) {
			float delay = i * DROP_DELAY;
			if (delay < state.age) {
				drop(shapes, state, heart, i, delay);
			}
		}
		shapes.submit(poseStack, collector);
		// Le halo vient après : dessiné en premier, il cacherait ce qu'il entoure.
		LightShapes halo = new LightShapes();
		halo.ball(heart, 0.47F, AcidColors.ACID, 0.5F);
		halo.submit(poseStack, collector.order(1));
		super.submit(state, poseStack, collector, camera);
	}

	/** Une goutte là où l'acide se trouvait un peu plus tôt, et qui commence à tomber. */
	private static void drop(LightShapes shapes, State state, Vector3f heart, int index, float delay) {
		float fallen = (float) AcidSpit.GRAVITY * delay * delay * 0.5F;
		Vector3f at = state.velocity.scale(-delay).toVector3f().add(heart).add(scatter(index, 0), scatter(index, 1) - 2.0F * fallen, scatter(index, 2));
		int color = index % 3 == 0 ? AcidColors.PALE : AcidColors.GREEN;
		shapes.cube(false, at, 0.2F * (1.0F - index / (DROPS + 1.0F)), index * 1.3F, color, 0.85F);
	}

	private static float scatter(int index, int axis) {
		return 0.1F * Mth.sin(index * 12.9F + axis * 4.1F);
	}

	/** Ce qu'il faut savoir d'une boule d'acide pour la dessiner. */
	public static final class State extends EntityRenderState {
		private float age;
		private Vec3 velocity = Vec3.ZERO;
	}
}
