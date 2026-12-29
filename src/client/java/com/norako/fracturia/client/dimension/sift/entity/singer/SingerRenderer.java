package com.norako.fracturia.client.dimension.sift.entity.singer;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.dimension.sift.entity.singer.Singer;
import com.norako.fracturia.dimension.sift.entity.singer.SingerAction;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

import java.util.List;

/** Rendu du Singer. Son long cou se courbe vers ce qu'il regarde, et ses yeux y glissent. */
public final class SingerRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<Singer, R> {
	/** @param yaw angle entre son regard et son corps, en degrés
	 * @param pitch angle de son regard vers le bas, en degrés */
	private record Look(float yaw, float pitch) {
	}

	private static final DataTicket<Look> LOOK = DataTicket.create("fracturia_singer_look", Look.class);
	/** Le modèle est dessiné en grand : 77 pixels sans les bois, pour une taille de 3 blocs (48 pixels). */
	private static final float SCALE = 48.0F / 77.0F;
	/** Ses bras ouverts et ses bois dépassent de sa hitbox. */
	private static final double REACH = 1.0;

	/** Le cou et la tête se partagent le mouvement. */
	private static final List<String> NECK = List.of("neck", "head");
	private static final float SHARE = 0.45F;
	/** Angle pour lequel l'iris touche le bord de l'œil. */
	private static final float EYE_ANGLE = 30.0F;

	public SingerRenderer(EntityRendererProvider.Context context) {
		super(context, new DefaultedEntityGeoModel<>(Fracturia.id("sift/singer/singer")));
		withScale(SCALE);
		withRenderLayer(new AutoGlowingGeoLayer<>(this));
		shadowRadius = 0.6F;
	}

	@Override
	protected AABB getBoundingBoxForCulling(Singer singer, float partialTick) {
		return super.getBoundingBoxForCulling(singer, partialTick).inflate(REACH);
	}

	@Override
	public void addRenderData(Singer singer, Void unused, R state, float partialTick) {
		boolean free = singer.action() == SingerAction.NONE;
		float yaw = Mth.wrapDegrees(Mth.rotLerp(partialTick, singer.yHeadRotO, singer.yHeadRot) - Mth.rotLerp(partialTick, singer.yBodyRotO, singer.yBodyRot));
		state.addGeckolibData(LOOK, free ? new Look(yaw, singer.getXRot(partialTick)) : new Look(0.0F, 0.0F));
	}

	@Override
	public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots snapshots) {
		super.adjustModelBonesForRender(pass, snapshots);
		Look look = pass.renderState().getOrDefaultGeckolibData(LOOK, (Look) null);
		if (look == null) {
			return;
		}
		for (String part : NECK) {
			snapshots.ifPresent(part, bone -> bone
				.setRotY(bone.getRotY() - look.yaw * SHARE * Mth.DEG_TO_RAD)
				.setRotX(bone.getRotX() - look.pitch * SHARE * Mth.DEG_TO_RAD));
		}
		float slide = Mth.clamp(look.yaw / EYE_ANGLE, -1.0F, 1.0F);
		for (String iris : List.of("right_iris", "left_iris")) {
			snapshots.ifPresent(iris, bone -> bone.setTranslateX(Mth.clamp(bone.getTranslateX() - slide, -1.0F, 1.0F)));
		}
	}
}
