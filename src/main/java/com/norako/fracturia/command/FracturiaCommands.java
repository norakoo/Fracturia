package com.norako.fracturia.command;

import com.norako.fracturia.lore.CelestialExecutor;
import com.norako.fracturia.progression.FracturiaAttachments;
import com.norako.fracturia.progression.PlayerProgress;
import java.util.Arrays;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Commandes de Fracturia. Pour l'instant : /fracturia progression, qui affiche la progression du joueur.
 */
public final class FracturiaCommands {
	private FracturiaCommands() {
	}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
			dispatcher.register(Commands.literal("fracturia")
				.then(Commands.literal("progression").executes(context -> {
					ServerPlayer player = context.getSource().getPlayerOrException();
					PlayerProgress progress = player.getAttachedOrCreate(FracturiaAttachments.PLAYER_PROGRESS);
					String defeated = Arrays.stream(CelestialExecutor.values())
						.filter(progress::hasDefeated)
						.map(CelestialExecutor::id)
						.collect(Collectors.joining(", "));
					context.getSource().sendSuccess(() -> Component.translatable(
						"command.fracturia.progression",
						progress.defeatedExecutors().size(),
						CelestialExecutor.COUNT,
						defeated.isEmpty() ? "-" : defeated
					), false);
					return 1;
				})))
		);
	}
}
