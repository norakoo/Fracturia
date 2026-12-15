package com.norako.fracturia.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.norako.fracturia.lore.CelestialExecutor;
import com.norako.fracturia.progression.FracturiaAttachments;
import com.norako.fracturia.progression.PlayerProgress;
import java.util.Arrays;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Commandes de Fracturia.
 *
 * <ul>
 *   <li>/fracturia progression : affiche la progression du joueur.</li>
 *   <li>/fracturia vaincre &lt;exécuteur&gt; : marque un Exécuteur comme vaincu (test, opérateurs seulement).</li>
 *   <li>/fracturia reinitialiser : remet la progression à zéro (test, opérateurs seulement).</li>
 * </ul>
 */
public final class FracturiaCommands {
	private static final DynamicCommandExceptionType UNKNOWN_EXECUTOR = new DynamicCommandExceptionType(
		id -> Component.translatable("command.fracturia.unknown_executor", id)
	);

	private FracturiaCommands() {
	}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
			dispatcher.register(Commands.literal("fracturia")
				.then(Commands.literal("progression")
					.executes(FracturiaCommands::showProgress))
				.then(Commands.literal("vaincre")
					.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
					.then(Commands.argument("executeur", StringArgumentType.word())
						.suggests((context, builder) -> SharedSuggestionProvider.suggest(
							Arrays.stream(CelestialExecutor.values()).map(CelestialExecutor::id), builder))
						.executes(FracturiaCommands::markDefeated)))
				.then(Commands.literal("reinitialiser")
					.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
					.executes(FracturiaCommands::resetProgress)))
		);
	}

	private static int showProgress(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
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
	}

	private static int markDefeated(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		String id = StringArgumentType.getString(context, "executeur");
		CelestialExecutor executor = Arrays.stream(CelestialExecutor.values())
			.filter(candidate -> candidate.id().equals(id))
			.findFirst()
			.orElseThrow(() -> UNKNOWN_EXECUTOR.create(id));
		PlayerProgress progress = player.getAttachedOrCreate(FracturiaAttachments.PLAYER_PROGRESS);
		player.setAttached(FracturiaAttachments.PLAYER_PROGRESS, progress.withDefeated(executor));
		context.getSource().sendSuccess(() -> Component.translatable("command.fracturia.defeated", executor.id()), true);
		return 1;
	}

	private static int resetProgress(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		player.setAttached(FracturiaAttachments.PLAYER_PROGRESS, PlayerProgress.EMPTY);
		context.getSource().sendSuccess(() -> Component.translatable("command.fracturia.reset"), true);
		return 1;
	}
}
