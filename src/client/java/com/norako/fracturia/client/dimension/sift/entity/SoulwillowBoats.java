package com.norako.fracturia.client.dimension.sift.entity;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.registry.FracturiaEntities;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.object.boat.BoatModel;
import net.minecraft.client.renderer.entity.BoatRenderer;

/**
 * Rendu des bateaux en Saulâme. Le jeu tire le chemin de leur texture du nom du modèle : textures/entity/sift/boat/soulwillow.png.
 */
public final class SoulwillowBoats {
	private static final ModelLayerLocation BOAT = new ModelLayerLocation(Fracturia.id("sift/boat/soulwillow"), "main");
	private static final ModelLayerLocation CHEST_BOAT = new ModelLayerLocation(Fracturia.id("sift/chest_boat/soulwillow"), "main");

	private SoulwillowBoats() {
	}

	public static void register() {
		ModelLayerRegistry.registerModelLayer(BOAT, BoatModel::createBoatModel);
		ModelLayerRegistry.registerModelLayer(CHEST_BOAT, BoatModel::createChestBoatModel);
		EntityRendererRegistry.register(FracturiaEntities.SOULWILLOW_BOAT, context -> new BoatRenderer(context, BOAT));
		EntityRendererRegistry.register(FracturiaEntities.SOULWILLOW_CHEST_BOAT, context -> new BoatRenderer(context, CHEST_BOAT));
	}
}
