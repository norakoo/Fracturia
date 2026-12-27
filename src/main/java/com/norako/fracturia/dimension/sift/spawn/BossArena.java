package com.norako.fracturia.dimension.sift.spawn;

import com.norako.fracturia.dimension.sift.entity.humbler_imago.HumblerImago;
import com.norako.fracturia.dimension.sift.structure.BurrowStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;

/** Les endroits réservés à un boss : aucune autre créature n'y apparaît d'elle-même. */
public final class BossArena {
	/** Autour d'un Humbler Imago réveillé ailleurs que dans son terrier : son arène, et de quoi garder les autres à distance. */
	private static final double IMAGO_RANGE = 63.0;

	private BossArena() {
	}

	/** Vrai dans le terrier de l'Humbler Imago, qu'il dorme, qu'il se batte ou qu'il soit mort, et autour de tout Imago vivant. */
	public static boolean isReserved(ServerLevel level, BlockPos pos) {
		return BurrowStructure.contains(level.structureManager(), pos)
			|| !level.getEntitiesOfClass(HumblerImago.class, new AABB(pos).inflate(IMAGO_RANGE), HumblerImago::isAlive).isEmpty();
	}
}
