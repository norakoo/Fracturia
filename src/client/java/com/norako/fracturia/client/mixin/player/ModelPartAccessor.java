package com.norako.fracturia.client.mixin.player;

import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Ouvre les pièces d'un modèle, pour pouvoir les couper en deux. */
@Mixin(ModelPart.class)
public interface ModelPartAccessor {
	@Accessor("cubes")
	List<ModelPart.Cube> fracturia$cubes();

	@Mutable
	@Accessor("cubes")
	void fracturia$setCubes(List<ModelPart.Cube> cubes);

	@Accessor("children")
	Map<String, ModelPart> fracturia$children();
}
