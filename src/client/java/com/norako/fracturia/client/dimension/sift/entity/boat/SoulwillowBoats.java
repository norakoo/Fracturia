package com.norako.fracturia.client.dimension.sift.entity.boat;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.registry.FracturiaEntities;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.object.boat.BoatModel;
import net.minecraft.client.renderer.entity.BoatRenderer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.entity.vehicle.boat.ChestBoat;

/**
 * Rendu des bateaux en Saulâme, commun et pâle. Le jeu tire le chemin de leur texture du nom du modèle : textures/entity/sift/boat/soulwillow.png.
 */
public final class SoulwillowBoats {
	private SoulwillowBoats() {
	}

	public static void register() {
		register("soulwillow", FracturiaEntities.SOULWILLOW_BOAT, FracturiaEntities.SOULWILLOW_CHEST_BOAT);
		register("pale_soulwillow", FracturiaEntities.PALE_SOULWILLOW_BOAT, FracturiaEntities.PALE_SOULWILLOW_CHEST_BOAT);
	}

	private static void register(String wood, EntityType<Boat> boat, EntityType<ChestBoat> chestBoat) {
		ModelLayerLocation layer = new ModelLayerLocation(Fracturia.id("sift/boat/" + wood), "main");
		ModelLayerLocation chestLayer = new ModelLayerLocation(Fracturia.id("sift/chest_boat/" + wood), "main");
		ModelLayerRegistry.registerModelLayer(layer, BoatModel::createBoatModel);
		ModelLayerRegistry.registerModelLayer(chestLayer, BoatModel::createChestBoatModel);
		EntityRendererRegistry.register(boat, context -> new BoatRenderer(context, layer));
		EntityRendererRegistry.register(chestBoat, context -> new BoatRenderer(context, chestLayer));
	}
}
