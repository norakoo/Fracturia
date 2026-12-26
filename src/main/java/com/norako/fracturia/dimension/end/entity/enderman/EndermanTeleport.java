package com.norako.fracturia.dimension.end.entity.enderman;

import com.norako.fracturia.registry.FracturiaAttachments;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * La dernière téléportation d'un Enderman. Elle est instantanée pour le serveur : ceci sert seulement à la dessiner.
 *
 * @param from    là où il était
 * @param to      là où il est arrivé
 * @param bodyRot vers où il était tourné
 * @param time    temps de jeu du monde
 */
public record EndermanTeleport(Vec3 from, Vec3 to, float bodyRot, long time) {
	public static final StreamCodec<ByteBuf, EndermanTeleport> STREAM_CODEC = StreamCodec.composite(
		Vec3.STREAM_CODEC, EndermanTeleport::from,
		Vec3.STREAM_CODEC, EndermanTeleport::to,
		ByteBufCodecs.FLOAT, EndermanTeleport::bodyRot,
		ByteBufCodecs.VAR_LONG, EndermanTeleport::time,
		EndermanTeleport::new
	);

	public static @Nullable EndermanTeleport of(Enderman enderman) {
		return enderman.getAttached(FracturiaAttachments.ENDERMAN_TELEPORT);
	}

	public static void record(Enderman enderman, Vec3 from) {
		enderman.setAttached(FracturiaAttachments.ENDERMAN_TELEPORT,
			new EndermanTeleport(from, enderman.position(), enderman.yBodyRot, enderman.level().getGameTime()));
	}
}
