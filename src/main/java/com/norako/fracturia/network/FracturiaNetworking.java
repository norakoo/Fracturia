package com.norako.fracturia.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

/**
 * Déclare les messages réseau échangés entre le serveur et le client.
 */
public final class FracturiaNetworking {
	private FracturiaNetworking() {
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(BossBarStylePayload.TYPE, BossBarStylePayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(AdvancementCountsPayload.TYPE, AdvancementCountsPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(PlayerProgressPayload.TYPE, PlayerProgressPayload.CODEC);
	}
}
