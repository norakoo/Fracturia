package com.norako.fracturia.dimension.sift.entity.warden;

import com.norako.fracturia.registry.FracturiaAttachments;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.monster.warden.Warden;
import org.jspecify.annotations.Nullable;

/**
 * Le mouvement en cours d'un Warden, connu du serveur et des joueurs qui le voient.
 *
 * @param start temps de jeu du monde au début du mouvement
 */
public record WardenAction(WardenMove move, long start) {
	public static final StreamCodec<ByteBuf, WardenAction> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.idMapper(id -> WardenMove.values()[id], WardenMove::ordinal), WardenAction::move,
		ByteBufCodecs.VAR_LONG, WardenAction::start,
		WardenAction::new
	);

	/** Le plongeon commence ici : avant, on peut encore le frapper. */
	private static final int DIVE = 50;
	/** Il est retombé sur ses pieds. */
	private static final int LANDED = 24;

	public static @Nullable WardenAction of(Warden warden) {
		return warden.getAttached(FracturiaAttachments.WARDEN_ACTION);
	}

	public static void begin(Warden warden, WardenMove move) {
		warden.setAttached(FracturiaAttachments.WARDEN_ACTION, new WardenAction(move, warden.level().getGameTime()));
	}

	public static void end(Warden warden) {
		warden.removeAttached(FracturiaAttachments.WARDEN_ACTION);
	}

	public static boolean isHelpless(Warden warden) {
		WardenAction action = of(warden);
		return action != null && action.move.isHelpless();
	}

	/** Sous terre pendant la plongée en combat : intouchable. */
	public static boolean isUnderground(Warden warden) {
		WardenAction action = of(warden);
		if (action == null) {
			return false;
		}
		return switch (action.move) {
			case BURROW -> action.elapsed(warden) >= DIVE;
			case SURFACE -> action.elapsed(warden) < LANDED;
			default -> false;
		};
	}

	/** Ticks écoulés depuis le début. */
	public int elapsed(Warden warden) {
		return (int) (warden.level().getGameTime() - start);
	}
}
