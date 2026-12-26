package com.norako.fracturia.dimension.end.entity.enderman;

import com.norako.fracturia.registry.FracturiaAttachments;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Le mouvement en cours d'un Enderman, connu du serveur et des joueurs qui le voient.
 *
 * @param start temps de jeu du monde au début du mouvement
 * @param block le bloc qu'il ramasse, ou la place de celui qu'il pose
 * @param spot  où il se tient pour le ramasser : les joueurs l'y voient tout de suite, sans glisser
 */
public record EndermanAction(EndermanMove move, long start, Optional<BlockPos> block, Optional<Vec3> spot) {
	public static final StreamCodec<ByteBuf, EndermanAction> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.idMapper(id -> EndermanMove.values()[id], EndermanMove::ordinal), EndermanAction::move,
		ByteBufCodecs.VAR_LONG, EndermanAction::start,
		ByteBufCodecs.optional(BlockPos.STREAM_CODEC), EndermanAction::block,
		ByteBufCodecs.optional(Vec3.STREAM_CODEC), EndermanAction::spot,
		EndermanAction::new
	);

	public static @Nullable EndermanAction of(Enderman enderman) {
		return enderman.getAttached(FracturiaAttachments.ENDERMAN_ACTION);
	}

	public static void begin(Enderman enderman, EndermanMove move, @Nullable BlockPos block) {
		begin(enderman, move, block, null);
	}

	public static void begin(Enderman enderman, EndermanMove move, @Nullable BlockPos block, @Nullable Vec3 spot) {
		enderman.setAttached(FracturiaAttachments.ENDERMAN_ACTION, new EndermanAction(move, enderman.level().getGameTime(), Optional.ofNullable(block), Optional.ofNullable(spot)));
	}

	public static void end(Enderman enderman) {
		enderman.removeAttached(FracturiaAttachments.ENDERMAN_ACTION);
	}

	public static boolean isHelpless(Enderman enderman) {
		EndermanAction action = of(enderman);
		return action != null && action.elapsed(enderman) < action.move.helpless();
	}

	/** Ticks écoulés depuis le début. */
	public int elapsed(Enderman enderman) {
		return (int) (enderman.level().getGameTime() - start);
	}
}
