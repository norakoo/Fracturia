package com.norako.fracturia.client.dimension.sift.entity.stalker;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.client.dimension.sift.entity.trapper.ClawLayer;
import com.norako.fracturia.dimension.sift.entity.stalker.Stalker;
import com.norako.fracturia.dimension.sift.entity.stalker.StalkerAction;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.function.Function;

/** Rendu du Stalker. Ses iris glissent dans ses yeux, et chacune de ses six longues griffes bouge à part. */
public final class StalkerRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<Stalker, R> {
	static final int CLAWS = 3;
	static final float CLAW_WIDTH = 2.0F;
	static final float CLAW_LENGTH = 11.0F;
	/** Ses griffes et leur lumière dépassent beaucoup de sa hitbox, en blocs. */
	private static final double REACH = 3.0;

	public StalkerRenderer(EntityRendererProvider.Context context) {
		super(context, new DefaultedEntityGeoModel<>(Fracturia.id("sift/stalker/stalker")));
		addClaws(this, RenderTypes::entityCutoutCull);
		withRenderLayer(new StalkerLightLayer<>(this));
		shadowRadius = 0.5F;
	}

	/** Les trois griffes d'une main n'ont pas le même dessin : chacune a sa bande sur la texture. */
	static <T extends Entity & GeoAnimatable, R extends EntityRenderState & GeoRenderState> void addClaws(GeoEntityRenderer<T, R> renderer, Function<Identifier, RenderType> renderType) {
		for (int i = 0; i < CLAWS; i++) {
			renderer.withRenderLayer(new ClawLayer<>(renderer, renderType,
				new ClawLayer.Claws(List.of("left_claw_" + i, "right_claw_" + i), List.of(), CLAW_WIDTH, CLAW_LENGTH, 92.0F + i * CLAW_WIDTH, 0.0F, 128.0F, 64.0F)));
		}
	}

	@Override
	protected AABB getBoundingBoxForCulling(Stalker stalker, float partialTick) {
		AABB box = super.getBoundingBoxForCulling(stalker, partialTick);
		return stalker.action() == StalkerAction.NONE ? box.inflate(0.5) : box.inflate(REACH);
	}
}
