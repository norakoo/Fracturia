package com.norako.fracturia.client;

import com.norako.fracturia.client.advancement.progress.ClientAdvancementCounts;
import com.norako.fracturia.client.bossbar.BossBarStyles;
import com.norako.fracturia.client.bossbar.HdBossBarOverlay;
import com.norako.fracturia.client.bossbar.HdBossBarStyles;
import com.norako.fracturia.client.config.FracturiaClientConfig;
import com.norako.fracturia.client.hud.AdvancementRift;
import com.norako.fracturia.client.progress.ClientPlayerProgress;
import com.norako.fracturia.client.render.TestBossRenderer;
import com.norako.fracturia.network.AdvancementCountsPayload;
import com.norako.fracturia.network.BossBarStylePayload;
import com.norako.fracturia.network.PlayerProgressPayload;
import com.norako.fracturia.registry.FracturiaEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

/**
 * Point d'entrée client : rendu, écrans, modèles animés.
 */
public final class FracturiaClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		FracturiaClientConfig.load();
		HdBossBarStyles.registerDefaults();
		EntityRendererRegistry.register(FracturiaEntities.TEST_BOSS, TestBossRenderer::new);

		ClientPlayNetworking.registerGlobalReceiver(BossBarStylePayload.TYPE,
			(payload, context) -> BossBarStyles.put(payload.barId(), payload.style()));
		ClientPlayNetworking.registerGlobalReceiver(AdvancementCountsPayload.TYPE,
			(payload, context) -> ClientAdvancementCounts.update(payload));
		ClientPlayNetworking.registerGlobalReceiver(PlayerProgressPayload.TYPE,
			(payload, context) -> ClientPlayerProgress.update(payload));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			BossBarStyles.clear();
			HdBossBarOverlay.clear();
			ClientAdvancementCounts.clear();
			ClientPlayerProgress.clear();
			AdvancementRift.clear();
		});
	}
}
