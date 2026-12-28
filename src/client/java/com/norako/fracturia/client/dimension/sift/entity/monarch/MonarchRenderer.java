package com.norako.fracturia.client.dimension.sift.entity.monarch;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.client.dimension.sift.entity.trapper.ClawLayer;
import com.norako.fracturia.dimension.sift.entity.monarch.Monarch;
import com.norako.fracturia.dimension.sift.entity.monarch.MonarchAction;
import com.norako.fracturia.dimension.sift.entity.monarch.MonarchBody;
import com.norako.fracturia.dimension.sift.entity.monarch.MonarchEcho;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.function.Function;

/** Rendu du Monarch, et de son Echo : le même corps, spectral et transparent. */
public final class MonarchRenderer<T extends MonarchBody, R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<T, R> {
	private static final Identifier MODEL = Fracturia.id("sift/monarch/monarch");
	private static final DataTicket<MonarchEffects> EFFECTS = DataTicket.create("fracturia_monarch_effects", MonarchEffects.class);

	/** Ses plumes et leurs lumières débordent beaucoup de sa hitbox, en blocs. */
	private static final double AROUND = 3.0;
	private static final double AROUND_ACTION = 9.0;
	/** Il tombe de cette hauteur. */
	private static final double SKY = 30.0;

	private static final float TEXTURE = 128.0F;
	static final float FEATHER_LENGTH = 42.0F;
	private static final float ECHO_ALPHA = 0.8F;

	private final boolean spectral;

	private MonarchRenderer(EntityRendererProvider.Context context, DefaultedEntityGeoModel<T> model, boolean spectral) {
		super(context, model);
		this.spectral = spectral;
		addFeathers(spectral ? RenderTypes::entityTranslucentCull : RenderTypes::entityCutoutCull);
		withRenderLayer(new MonarchLightLayer<>(this));
		shadowRadius = spectral ? 0.0F : 1.1F;
	}

	public static <R extends EntityRenderState & GeoRenderState> MonarchRenderer<Monarch, R> solid(EntityRendererProvider.Context context) {
		return new MonarchRenderer<>(context, new DefaultedEntityGeoModel<>(MODEL), false);
	}

	public static <R extends EntityRenderState & GeoRenderState> MonarchRenderer<MonarchEcho, R> spectral(EntityRendererProvider.Context context) {
		return new MonarchRenderer<>(context, new DefaultedEntityGeoModel<MonarchEcho>(MODEL).withAltTexture(Fracturia.id("sift/monarch/monarch_echo")), true);
	}

	/** Trois rangées de plumes par bras : les grandes devant, les moyennes, puis le duvet. */
	private void addFeathers(Function<Identifier, RenderType> type) {
		int[] middleWidths = {4, 4, 5};
		int middleU = 25;
		for (int i = 0; i < 3; i++) {
			feathers(type, "feather_" + i, 3.0F, FEATHER_LENGTH, 16.0F + 3.0F * i);
			feathers(type, "middle_feather_" + i, middleWidths[i], 34.0F, middleU);
			middleU += middleWidths[i];
		}
		feathers(type, "down", 14.0F, 19.0F, 38.0F);
	}

	private void feathers(Function<Identifier, RenderType> type, String name, float width, float length, float u) {
		withRenderLayer(new ClawLayer<>(this, type, new ClawLayer.Claws(List.of("left_" + name), List.of("right_" + name), width, length, u, 56.0F, TEXTURE, TEXTURE)));
	}

	@Override
	protected AABB getBoundingBoxForCulling(T monarch, float partialTick) {
		AABB box = super.getBoundingBoxForCulling(monarch, partialTick);
		if (monarch.action() == MonarchAction.SPAWN) {
			return box.inflate(AROUND_ACTION).expandTowards(0.0, SKY, 0.0);
		}
		return box.inflate(monarch.action() == MonarchAction.NONE ? AROUND : AROUND_ACTION);
	}

	@Override
	public void addRenderData(T monarch, Void unused, R state, float partialTick) {
		if (spectral) {
			state.lightCoords = LightCoordsUtil.FULL_BRIGHT;
		}
		state.addGeckolibData(EFFECTS, MonarchEffects.of(monarch, spectral, partialTick));
	}

	@Override
	public void submit(R state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		super.submit(state, poseStack, collector, camera);
		MonarchEffects effects = state.getOrDefaultGeckolibData(EFFECTS, (MonarchEffects) null);
		if (effects != null) {
			effects.submit(poseStack, collector);
		}
	}

	@Override
	public int getRenderColor(T monarch, Void unused, float partialTick) {
		return spectral ? ARGB.white(ECHO_ALPHA * echoShown(monarch, partialTick)) : super.getRenderColor(monarch, unused, partialTick);
	}

	/** Le reflet se forme en se détachant, et s'efface quand il meurt. */
	private static float echoShown(MonarchBody echo, float partialTick) {
		float time = echo.actionTime(partialTick);
		return switch (echo.action()) {
			case EMERGE -> MonarchEffects.smooth(time, 0.0F, 6.0F);
			case DEATH -> 1.0F - MonarchEffects.smooth(time, 20.0F, 60.0F);
			default -> 1.0F;
		};
	}

	@Override
	public RenderType getRenderType(R state, Identifier texture) {
		return spectral ? RenderTypes.entityTranslucentEmissive(texture) : super.getRenderType(state, texture);
	}

	/** Sa mort a sa propre animation : il ne bascule pas une seconde fois et ne rougit pas. */
	@Override
	protected float getDeathMaxRotation(GeoRenderState state) {
		return 0.0F;
	}

	@Override
	public int getPackedOverlay(T monarch, Void unused, float u, float partialTick) {
		return monarch.isDeadOrDying() ? OverlayTexture.NO_OVERLAY : super.getPackedOverlay(monarch, unused, u, partialTick);
	}
}
