package com.norako.fracturia.client.dimension.end.entity.enderman;

import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Ce qu'il faut dessiner d'un Enderman à cette image.
 *
 * @param pose   sa pose
 * @param parts  la place de chaque pièce autour de lui, en pixels, dans le sens du monde
 * @param ghosts les silhouettes laissées là où il était
 * @param flash  de 0 à 1 : il vient de sauter, il luit
 * @param claw   sa traînée de griffe, de 0 à 1, négative pour le bras gauche
 */
record EndermanView(EndermanPose pose, Matrix4f[] parts, List<Ghost> ghosts, float flash, float claw) {
	static final RenderStateDataKey<EndermanView> KEY = RenderStateDataKey.create(() -> "fracturia:enderman_view");

	/**
	 * Une silhouette violette.
	 *
	 * @param at       où était l'Enderman
	 * @param carrying s'il portait un bloc
	 * @param fade     de 1, neuve, à 0
	 * @param seed     pour que ses morceaux ne se dispersent pas toujours pareil
	 */
	record Ghost(Vec3 at, Matrix4f[] parts, boolean carrying, float fade, int seed) {
	}
}
