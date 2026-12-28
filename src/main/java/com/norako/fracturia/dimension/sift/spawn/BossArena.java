package com.norako.fracturia.dimension.sift.spawn;

import com.norako.fracturia.dimension.sift.entity.humbler_imago.HumblerImago;
import com.norako.fracturia.dimension.sift.entity.monarch.Monarch;
import com.norako.fracturia.dimension.sift.structure.BurrowStructure;
import com.norako.fracturia.dimension.sift.structure.NestStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;

/** Les endroits réservés à un boss : aucune autre créature n'y apparaît d'elle-même. */
public final class BossArena {
	/** Autour d'un Humbler Imago réveillé ailleurs que dans son terrier : son arène, et de quoi garder les autres à distance. */
	private static final double IMAGO_RANGE = 63.0;
	/** La même chose autour d'un Monarch tombé loin d'un nid. */
	private static final double MONARCH_RANGE = 48.0;

	private BossArena() {
	}

	/** Vrai dans l'arène d'un boss, qu'il soit là ou non, et autour de tout Humbler Imago ou Monarch vivant. */
	public static boolean isReserved(ServerLevel level, BlockPos pos) {
		return BurrowStructure.contains(level.structureManager(), pos)
			|| NestStructure.find(level.structureManager(), pos) != null
			|| !level.getEntitiesOfClass(HumblerImago.class, new AABB(pos).inflate(IMAGO_RANGE), HumblerImago::isAlive).isEmpty()
			|| !level.getEntitiesOfClass(Monarch.class, new AABB(pos).inflate(MONARCH_RANGE), Monarch::isAlive).isEmpty();
	}
}
