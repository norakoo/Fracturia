package com.norako.fracturia.dimension.sift.portal;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/**
 * L'ouverture d'un portail : on y entre et on en sort par la même face.
 *
 * @param first un bout de la rangée du bas de la membrane
 * @param last  l'autre bout de cette rangée
 * @param front le côté par lequel on sort
 */
public record SiftGate(BlockPos first, BlockPos last, Direction front) {
	/** Distance maximale entre le milieu d'une ouverture et un de ses blocs. */
	private static final double REACH = 24.0;

	public static final Codec<SiftGate> CODEC = RecordCodecBuilder.create(instance -> instance.group(
		BlockPos.CODEC.fieldOf("first").forGetter(SiftGate::first),
		BlockPos.CODEC.fieldOf("last").forGetter(SiftGate::last),
		Direction.CODEC.fieldOf("front").forGetter(SiftGate::front)
	).apply(instance, SiftGate::new));

	/** Le milieu du bas de la membrane, là où se posent les pieds. */
	Vec3 middle() {
		return Vec3.atBottomCenterOf(this.first).add(Vec3.atBottomCenterOf(this.last)).scale(0.5);
	}

	boolean contains(BlockPos membrane) {
		return middle().closerThan(Vec3.atBottomCenterOf(membrane), REACH);
	}
}
