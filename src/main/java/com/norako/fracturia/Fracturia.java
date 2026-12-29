package com.norako.fracturia;

import com.norako.fracturia.advancement.AdvancementCountRules;
import com.norako.fracturia.command.FracturiaCommands;
import com.norako.fracturia.corruption.Corruption;
import com.norako.fracturia.dimension.sift.entity.echo_golem.EchoRefuge;
import com.norako.fracturia.dimension.sift.ichor.IchorTouch;
import com.norako.fracturia.dimension.sift.item.ImagoCarapace;
import com.norako.fracturia.dimension.sift.item.PlumeDash;
import com.norako.fracturia.dimension.sift.item.SiftRemedies;
import com.norako.fracturia.dimension.sift.loot.SiftLoot;
import com.norako.fracturia.dimension.sift.ritual.SiftRituals;
import com.norako.fracturia.dimension.sift.soul.SoulEvents;
import com.norako.fracturia.dimension.sift.spawn.CorruptedSpawner;
import com.norako.fracturia.dimension.sift.spawn.HarmonizerSpawner;
import com.norako.fracturia.dimension.sift.spawn.HumblerBurrowerSpawner;
import com.norako.fracturia.dimension.sift.spawn.MonarchSpawner;
import com.norako.fracturia.network.FracturiaNetworking;
import com.norako.fracturia.progression.FracturiaProgression;
import com.norako.fracturia.registry.FracturiaAttachments;
import com.norako.fracturia.registry.FracturiaBlocks;
import com.norako.fracturia.registry.FracturiaCreativeTabs;
import com.norako.fracturia.registry.FracturiaDataComponents;
import com.norako.fracturia.registry.FracturiaEffects;
import com.norako.fracturia.registry.FracturiaEntities;
import com.norako.fracturia.registry.FracturiaEnvironmentAttributes;
import com.norako.fracturia.registry.FracturiaFeatures;
import com.norako.fracturia.registry.FracturiaFluids;
import com.norako.fracturia.registry.FracturiaItems;
import com.norako.fracturia.registry.FracturiaMenus;
import com.norako.fracturia.registry.FracturiaParticles;
import com.norako.fracturia.registry.FracturiaSounds;
import com.norako.fracturia.registry.FracturiaStructures;
import com.norako.fracturia.registry.FracturiaTriggers;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Point d'entrée commun (client et serveur) de Fracturia.
 */
public final class Fracturia implements ModInitializer {
	public static final String MOD_ID = "fracturia";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		AdvancementCountRules.load();
		FracturiaNetworking.register();
		FracturiaSounds.register();
		FracturiaParticles.register();
		FracturiaFluids.register();
		FracturiaBlocks.register();
		FracturiaDataComponents.register();
		FracturiaItems.register();
		FracturiaEffects.register();
		FracturiaEntities.register();
		FracturiaEnvironmentAttributes.register();
		FracturiaFeatures.register();
		FracturiaStructures.register();
		FracturiaMenus.register();
		FracturiaCreativeTabs.register();
		FracturiaAttachments.register();
		Corruption.register();
		SiftRituals.register();
		EchoRefuge.register();
		SoulEvents.register();
		SiftLoot.register();
		SiftRemedies.register();
		ImagoCarapace.register();
		PlumeDash.register();
		CorruptedSpawner.register();
		HarmonizerSpawner.register();
		HumblerBurrowerSpawner.register();
		MonarchSpawner.register();
		IchorTouch.register();
		FracturiaTriggers.register();
		FracturiaCommands.register();
		FracturiaProgression.register();
		LOGGER.info("Fracturia initialisé");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
