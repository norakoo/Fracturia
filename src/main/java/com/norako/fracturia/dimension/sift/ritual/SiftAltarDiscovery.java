package com.norako.fracturia.dimension.sift.ritual;

import com.norako.fracturia.Fracturia;
import com.norako.fracturia.registry.FracturiaBlocks;
import com.norako.fracturia.registry.FracturiaTriggers;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Succès liés à l'autel d'une Ancient City : le voir pour la première fois, puis assister à son réveil.
 */
public final class SiftAltarDiscovery {
	private static final Identifier ADVANCEMENT = Fracturia.id("sift/a_new_chapter");
	private static final int CHECK_INTERVAL = 20;
	private static final int AWAKENING_RANGE = 24;

	private SiftAltarDiscovery() {
	}

	public static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.getGameTime() % CHECK_INTERVAL == 0) {
				level.players().forEach(player -> check(level, player));
			}
		});
	}

	/** L'Echo Golem arrive : tous les joueurs proches de l'autel l'entendent. */
	static void onAwakened(ServerLevel level, BlockPos altar) {
		level.getPlayers(player -> player.blockPosition().closerThan(altar, AWAKENING_RANGE))
			.forEach(FracturiaTriggers.SIFT_ALTAR_AWAKENED::trigger);
	}

	/** L'autel n'est cherché bloc par bloc que dans une Ancient City, et pour un joueur qui ne l'a jamais vu. */
	private static void check(ServerLevel level, ServerPlayer player) {
		AdvancementHolder advancement = level.getServer().getAdvancements().get(ADVANCEMENT);
		if (advancement == null || player.isSpectator() || player.getAdvancements().getOrStartProgress(advancement).isDone()
			|| !level.structureManager().getStructureWithPieceAt(player.blockPosition(), structure -> structure.is(BuiltinStructures.ANCIENT_CITY)).isValid()) {
			return;
		}
		SiftAltar.find(level, player.blockPosition())
			.filter(slots -> slots.stream().anyMatch(slot -> canSee(level, player, slot)))
			.ifPresent(slots -> FracturiaTriggers.SIFT_ALTAR_FOUND.trigger(player));
	}

	/** Le regard peut s'arrêter sur une ardoise ou sur un bloc musical posé dessus. */
	private static boolean canSee(ServerLevel level, ServerPlayer player, BlockPos slot) {
		BlockHitResult hit = level.clip(new ClipContext(player.getEyePosition(), Vec3.atCenterOf(slot),
			ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		BlockState seen = level.getBlockState(hit.getBlockPos());
		return seen.is(FracturiaBlocks.SONOROUS_DEEPSLATE) || seen.is(FracturiaBlocks.SOUL_NOTE_BLOCK);
	}
}
