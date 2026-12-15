package com.norako.fracturia.client;

import com.norako.fracturia.client.render.TestBossRenderer;
import com.norako.fracturia.registry.FracturiaEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

/**
 * Point d'entrée client : rendu, écrans, modèles animés.
 */
public final class FracturiaClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		EntityRendererRegistry.register(FracturiaEntities.TEST_BOSS, TestBossRenderer::new);
	}
}
