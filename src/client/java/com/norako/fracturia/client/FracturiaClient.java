package com.norako.fracturia.client;

import com.norako.fracturia.client.config.FracturiaClientConfig;
import com.norako.fracturia.client.dimension.sift.entity.boat.SoulwillowBoats;
import com.norako.fracturia.client.dimension.sift.entity.echo_golem.EchoGolemRenderer;
import com.norako.fracturia.client.dimension.sift.entity.echo_golem.WildEchoGolemRenderer;
import com.norako.fracturia.client.dimension.sift.entity.harmonizer.HarmonizerRenderer;
import com.norako.fracturia.client.dimension.sift.entity.humbler_burrower.HumblerBurrowerRenderer;
import com.norako.fracturia.client.dimension.sift.entity.humbler_burrower.PoisonClodRenderer;
import com.norako.fracturia.client.dimension.sift.entity.humbler_burrower.PoisonCloudRenderer;
import com.norako.fracturia.client.dimension.sift.entity.humbler_grub.AcidPuddleRenderer;
import com.norako.fracturia.client.dimension.sift.entity.humbler_grub.AcidSpitRenderer;
import com.norako.fracturia.client.dimension.sift.entity.humbler_grub.HumblerGrubRenderer;
import com.norako.fracturia.client.dimension.sift.entity.humbler_imago.CarapaceTurretRenderer;
import com.norako.fracturia.client.dimension.sift.entity.humbler_imago.FireWaveRenderer;
import com.norako.fracturia.client.dimension.sift.entity.humbler_imago.HumblerImagoRenderer;
import com.norako.fracturia.client.dimension.sift.entity.humbler_imago.ImagoBoltRenderer;
import com.norako.fracturia.client.dimension.sift.entity.humbler_imago.ImagoCrystalRenderer;
import com.norako.fracturia.client.dimension.sift.entity.humbler_imago.SporeBreathRenderer;
import com.norako.fracturia.client.dimension.sift.entity.humbler_mite.HumblerMiteRenderer;
import com.norako.fracturia.client.dimension.sift.entity.humbler_mite.SporeCloudRenderer;
import com.norako.fracturia.client.dimension.sift.entity.humbler_nymph.HumblerNymphRenderer;
import com.norako.fracturia.client.dimension.sift.entity.hunter.HunterRenderer;
import com.norako.fracturia.client.dimension.sift.entity.hunter.SoulWaveRenderer;
import com.norako.fracturia.client.dimension.sift.entity.monarch.MonarchFeatherRenderer;
import com.norako.fracturia.client.dimension.sift.entity.monarch.MonarchRenderer;
import com.norako.fracturia.client.dimension.sift.entity.nester.NesterRenderer;
import com.norako.fracturia.client.dimension.sift.entity.pollinator.PollinatorRenderer;
import com.norako.fracturia.client.dimension.sift.entity.pollinator.SeedGlobeRenderer;
import com.norako.fracturia.client.dimension.sift.entity.pollinator.SeedShardRenderer;
import com.norako.fracturia.client.dimension.sift.entity.scavenger.ScavengerAfterimageRenderer;
import com.norako.fracturia.client.dimension.sift.entity.scavenger.ScavengerRenderer;
import com.norako.fracturia.client.dimension.sift.entity.scavenger.SoulProjectileRenderer;
import com.norako.fracturia.client.dimension.sift.entity.scavenger.SoulsicknessPoolRenderer;
import com.norako.fracturia.client.dimension.sift.entity.seedling.SeedlingRenderer;
import com.norako.fracturia.client.dimension.sift.entity.sentinel.SentinelDartRenderer;
import com.norako.fracturia.client.dimension.sift.entity.sentinel.SentinelRenderer;
import com.norako.fracturia.client.dimension.sift.entity.sprout.SproutRenderer;
import com.norako.fracturia.client.dimension.sift.entity.singer.SingerRenderer;
import com.norako.fracturia.client.dimension.sift.entity.soul.WanderingSoulRenderer;
import com.norako.fracturia.client.dimension.sift.entity.stalker.StalkerAfterimageRenderer;
import com.norako.fracturia.client.dimension.sift.entity.stalker.StalkerRenderer;
import com.norako.fracturia.client.dimension.sift.entity.trapper.MagicPillarRenderer;
import com.norako.fracturia.client.dimension.sift.entity.trapper.TrapperAfterimageRenderer;
import com.norako.fracturia.client.dimension.sift.entity.trapper.TrapperRenderer;
import com.norako.fracturia.client.dimension.sift.entity.warden.effect.ScreamOverlay;
import com.norako.fracturia.client.dimension.sift.forge.SoulForgeScreen;
import com.norako.fracturia.client.dimension.sift.hud.MonarchBanner;
import com.norako.fracturia.client.dimension.sift.hud.SiftVeins;
import com.norako.fracturia.client.dimension.sift.hud.SoulLantern;
import com.norako.fracturia.client.dimension.sift.hud.TideBanner;
import com.norako.fracturia.client.dimension.sift.ichor.IchorRenderer;
import com.norako.fracturia.client.dimension.sift.item.PlumeDashMotion;
import com.norako.fracturia.client.dimension.sift.item.SiftArmorLayer;
import com.norako.fracturia.client.dimension.sift.item.SiftiteSense;
import com.norako.fracturia.client.dimension.sift.knockdown.KnockdownOverlay;
import com.norako.fracturia.client.dimension.sift.knockdown.KnockdownView;
import com.norako.fracturia.client.dimension.sift.particle.SiftMoteParticle;
import com.norako.fracturia.client.dimension.sift.sky.SiftSky;
import com.norako.fracturia.client.entity.boss.test.TestBossRenderer;
import com.norako.fracturia.client.hud.bossbar.BossBarStyles;
import com.norako.fracturia.client.hud.bossbar.HdBossBarOverlay;
import com.norako.fracturia.client.hud.bossbar.HdBossBarStyles;
import com.norako.fracturia.client.hud.toast.AdvancementRift;
import com.norako.fracturia.client.progression.ClientPlayerProgress;
import com.norako.fracturia.client.screen.advancement.progress.ClientAdvancementCounts;
import com.norako.fracturia.network.payload.AdvancementCountsPayload;
import com.norako.fracturia.network.payload.BossBarGaugePayload;
import com.norako.fracturia.network.payload.BossBarStylePayload;
import com.norako.fracturia.network.payload.MonarchArrivalPayload;
import com.norako.fracturia.network.payload.PlayerProgressPayload;
import com.norako.fracturia.registry.FracturiaEntities;
import com.norako.fracturia.registry.FracturiaMenus;
import com.norako.fracturia.registry.FracturiaParticles;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.WardenRenderer;

/**
 * Point d'entrée client : rendu, écrans, modèles animés.
 */
public final class FracturiaClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		FracturiaClientConfig.load();
		HdBossBarStyles.registerDefaults();
		SiftVeins.register();
		ScreamOverlay.register();
		SiftSky.register();
		SoulLantern.register();
		SiftiteSense.register();
		PlumeDashMotion.register();
		SiftArmorLayer.register();
		TideBanner.register();
		MonarchBanner.register();
		IchorRenderer.register();
		KnockdownView.register();
		KnockdownOverlay.register();
		EntityRendererRegistry.register(FracturiaEntities.TEST_BOSS, TestBossRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.CORRUPTED_WEB, ThrownItemRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.ECHO_GOLEM, EchoGolemRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.WILD_ECHO_GOLEM, WildEchoGolemRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.SINGER, SingerRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.SIFT_WARDEN, WardenRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.SOUL, WanderingSoulRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.SEEDLING, SeedlingRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.POLLINATOR, PollinatorRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.SEED_GLOBE, SeedGlobeRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.SEED_SHARD, SeedShardRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.NESTER, NesterRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.SENTINEL, SentinelRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.SENTINEL_DART, SentinelDartRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.SPROUT, SproutRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.HARMONIZER, HarmonizerRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.HUMBLER_MITE, HumblerMiteRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.SPORE_CLOUD, SporeCloudRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.HUMBLER_GRUB, HumblerGrubRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.ACID_SPIT, AcidSpitRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.ACID_PUDDLE, AcidPuddleRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.HUMBLER_NYMPH, HumblerNymphRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.HUMBLER_BURROWER, HumblerBurrowerRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.POISON_CLOD, PoisonClodRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.POISON_CLOUD, PoisonCloudRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.HUMBLER_IMAGO, HumblerImagoRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.HUMBLER_IMAGO_PART, NoopRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.CARAPACE_TURRET, CarapaceTurretRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.IMAGO_BOLT, ImagoBoltRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.IMAGO_CRYSTAL, ImagoCrystalRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.FIRE_WAVE, FireWaveRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.SPORE_BREATH, SporeBreathRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.TRAPPER, TrapperRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.MAGIC_PILLAR, MagicPillarRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.TRAPPER_AFTERIMAGE, TrapperAfterimageRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.HUNTER, HunterRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.SOUL_WAVE, SoulWaveRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.SCAVENGER, ScavengerRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.SCAVENGER_AFTERIMAGE, ScavengerAfterimageRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.SOUL_PROJECTILE, SoulProjectileRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.SOULSICKNESS_POOL, SoulsicknessPoolRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.STALKER, StalkerRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.STALKER_AFTERIMAGE, StalkerAfterimageRenderer::new);
		EntityRendererRegistry.register(FracturiaEntities.MONARCH, MonarchRenderer::solid);
		EntityRendererRegistry.register(FracturiaEntities.MONARCH_ECHO, MonarchRenderer::spectral);
		EntityRendererRegistry.register(FracturiaEntities.MONARCH_FEATHER, MonarchFeatherRenderer::new);
		SoulwillowBoats.register();
		MenuScreens.register(FracturiaMenus.SOUL_FORGE, SoulForgeScreen::new);
		ParticleProviderRegistry.getInstance().register(FracturiaParticles.SIFT_MOTE, SiftMoteParticle.Provider::new);

		ClientPlayNetworking.registerGlobalReceiver(BossBarStylePayload.TYPE,
			(payload, context) -> BossBarStyles.put(payload.barId(), payload.style()));
		ClientPlayNetworking.registerGlobalReceiver(BossBarGaugePayload.TYPE,
			(payload, context) -> BossBarStyles.putGauge(payload.barId(), payload.value()));
		ClientPlayNetworking.registerGlobalReceiver(AdvancementCountsPayload.TYPE,
			(payload, context) -> ClientAdvancementCounts.update(payload));
		ClientPlayNetworking.registerGlobalReceiver(PlayerProgressPayload.TYPE,
			(payload, context) -> ClientPlayerProgress.update(payload));
		ClientPlayNetworking.registerGlobalReceiver(MonarchArrivalPayload.TYPE,
			(payload, context) -> MonarchBanner.show(payload.pos()));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			BossBarStyles.clear();
			HdBossBarOverlay.clear();
			ClientAdvancementCounts.clear();
			ClientPlayerProgress.clear();
			AdvancementRift.clear();
			SiftVeins.clear();
		});
	}
}
