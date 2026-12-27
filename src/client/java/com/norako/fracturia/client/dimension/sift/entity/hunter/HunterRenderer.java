package com.norako.fracturia.client.dimension.sift.entity.hunter;

import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.client.dimension.sift.entity.trapper.ClawLayer;
import com.norako.fracturia.dimension.sift.entity.hunter.Hunter;
import com.norako.fracturia.dimension.sift.entity.hunter.HunterAction;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.AABB;

import java.util.List;

/** Rendu du Hunter. Ses iris glissent dans ses yeux, et chacune de ses six longues griffes bouge à part. */
public final class HunterRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<Hunter, R> {
	private static final ClawLayer.Claws CLAWS = new ClawLayer.Claws(List.of("left_claw_0", "left_claw_1", "left_claw_2"), List.of("right_claw_0", "right_claw_1", "right_claw_2"),
		2.0F, 13.0F, 60.0F, 26.0F, 128.0F, 64.0F);
	/** Sa chaîne va loin : on le dessine même s'il est hors de l'écran, en blocs. */
	private static final double CHAIN = 16.0;
	private static final double ATTACK = 3.0;

	public HunterRenderer(EntityRendererProvider.Context context) {
		super(context, new DefaultedEntityGeoModel<>(Fracturia.id("sift/hunter/hunter")));
		withRenderLayer(new ClawLayer<>(this, RenderTypes::entityCutoutCull, CLAWS));
		withRenderLayer(new HunterLightLayer<>(this));
		shadowRadius = 0.5F;
	}

	@Override
	protected AABB getBoundingBoxForCulling(Hunter hunter, float partialTick) {
		AABB box = super.getBoundingBoxForCulling(hunter, partialTick);
		if (hunter.action() == HunterAction.NONE) {
			return box;
		}
		double reach = hunter.action() == HunterAction.LASSO || hunter.prey() != null ? CHAIN : ATTACK;
		return box.inflate(reach);
	}
}
