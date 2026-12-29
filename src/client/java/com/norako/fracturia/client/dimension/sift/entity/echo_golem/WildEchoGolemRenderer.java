package com.norako.fracturia.client.dimension.sift.entity.echo_golem;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.norako.fracturia.Fracturia;
import com.norako.fracturia.dimension.sift.entity.echo_golem.EchoGolemAction;
import com.norako.fracturia.dimension.sift.entity.echo_golem.WildEchoGolem;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** Rendu de l'Echo Golem sauvage : ses yeux et son buste suivent son regard, et son cube s'éteint quand il a peur. */
public final class WildEchoGolemRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<WildEchoGolem, R> {
	/** @param look angle entre son regard et son corps, en degrés
	 * @param dark vrai si son cube est éteint */
	private record Mood(float look, boolean dark) {
	}

	/** Le modèle mesure 42 pixels : on le réduit à 2,25 blocs (36 pixels). */
	private static final float SCALE = 36.0F / 42.0F;

	private static final DataTicket<Mood> MOOD = DataTicket.create("fracturia_echo_golem_mood", Mood.class);
	private static final Identifier DARK_TEXTURE = Fracturia.id("textures/entity/sift/echo_golem/echo_golem_off.png");

	/** Le cube clignote une fois tous les 3 ticks, puis reste éteint. */
	private static final float FLICKER_START = 1.0F;
	private static final float FLICKER_END = 12.0F;
	private static final float FLICKER = 3.0F;
	/** Le cube se rallume quand il est sorti du sol. */
	private static final float RELIT = 26.0F;

	/** Part du regard que suit le buste, et angle pour lequel l'iris touche le bord de l'œil. */
	private static final float CHEST_SHARE = 0.6F;
	private static final float EYE_ANGLE = 25.0F;

	public WildEchoGolemRenderer(EntityRendererProvider.Context context) {
		super(context, new Model());
		withScale(SCALE);
		withRenderLayer(new CubeLight<>(this));
		shadowRadius = 0.55F;
	}

	@Override
	public boolean shouldRender(WildEchoGolem golem, Frustum frustum, double x, double y, double z, float partialTick) {
		return golem.action() != EchoGolemAction.UNDERGROUND && super.shouldRender(golem, frustum, x, y, z, partialTick);
	}

	@Override
	public void addRenderData(WildEchoGolem golem, Void unused, R state, float partialTick) {
		float look = switch (golem.action()) {
			case NONE, SIT, SIT_DOWN, GET_UP -> Mth.wrapDegrees(Mth.rotLerp(partialTick, golem.yHeadRotO, golem.yHeadRot) - Mth.rotLerp(partialTick, golem.yBodyRotO, golem.yBodyRot));
			default -> 0.0F;
		};
		state.addGeckolibData(MOOD, new Mood(look, isDark(golem, golem.actionTime(partialTick))));
	}

	private static boolean isDark(WildEchoGolem golem, float time) {
		return switch (golem.action()) {
			case DIVE -> time >= FLICKER_END || time > FLICKER_START && (time - FLICKER_START) % FLICKER < FLICKER / 2.0F;
			case UNDERGROUND -> true;
			case APPEAR -> time < RELIT;
			default -> false;
		};
	}

	private static boolean isDark(GeoRenderState state) {
		Mood mood = state.getOrDefaultGeckolibData(MOOD, (Mood) null);
		return mood != null && mood.dark;
	}

	@Override
	public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots snapshots) {
		super.adjustModelBonesForRender(pass, snapshots);
		Mood mood = pass.renderState().getOrDefaultGeckolibData(MOOD, (Mood) null);
		if (mood == null || mood.look == 0.0F) {
			return;
		}
		snapshots.ifPresent("chest", chest -> chest.setRotY(chest.getRotY() - mood.look * CHEST_SHARE * Mth.DEG_TO_RAD));
		float slide = Mth.clamp(mood.look / EYE_ANGLE, -1.0F, 1.0F);
		for (String iris : new String[]{"right_iris", "left_iris"}) {
			snapshots.ifPresent(iris, bone -> bone.setTranslateX(Mth.clamp(bone.getTranslateX() - slide, -1.0F, 1.0F)));
		}
	}

	private static final class Model extends DefaultedEntityGeoModel<WildEchoGolem> {
		private Model() {
			super(Fracturia.id("sift/echo_golem/echo_golem"));
		}

		@Override
		public Identifier getTextureResource(GeoRenderState state) {
			return isDark(state) ? DARK_TEXTURE : super.getTextureResource(state);
		}
	}

	/** Le cube ne brille que s'il est allumé. */
	private static final class CubeLight<R extends EntityRenderState & GeoRenderState> extends AutoGlowingGeoLayer<WildEchoGolem, Void, R> {
		private CubeLight(WildEchoGolemRenderer<R> renderer) {
			super(renderer);
		}

		@Override
		public void submitRenderTask(RenderPassInfo<R> pass, SubmitNodeCollector collector) {
			if (!isDark(pass.renderState())) {
				super.submitRenderTask(pass, collector);
			}
		}
	}
}
