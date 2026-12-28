package com.norako.fracturia.network;

import com.norako.fracturia.network.payload.AdvancementCountsPayload;
import com.norako.fracturia.network.payload.BossBarGaugePayload;
import com.norako.fracturia.network.payload.BossBarStylePayload;
import com.norako.fracturia.network.payload.MonarchArrivalPayload;
import com.norako.fracturia.network.payload.PlayerProgressPayload;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

/**
 * Déclare les messages réseau échangés entre le serveur et le client.
 */
public final class FracturiaNetworking {
	private FracturiaNetworking() {
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(BossBarStylePayload.TYPE, BossBarStylePayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(BossBarGaugePayload.TYPE, BossBarGaugePayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(AdvancementCountsPayload.TYPE, AdvancementCountsPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(PlayerProgressPayload.TYPE, PlayerProgressPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(MonarchArrivalPayload.TYPE, MonarchArrivalPayload.CODEC);
	}
}
