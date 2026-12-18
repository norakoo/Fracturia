package com.norako.fracturia.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.norako.fracturia.lore.CelestialExecutor;
import com.norako.fracturia.progression.FracturiaProgression;
import com.norako.fracturia.progression.PlayerProgress;
import java.util.Arrays;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/**
 * Commandes de Fracturia.
 *
 * <ul>
 *   <li>/fracturia progression : affiche la progression du joueur.</li>
 *   <li>/fracturia vaincre &lt;exécuteur&gt; : marque un Exécuteur comme vaincu (test, opérateurs seulement).</li>
 *   <li>/fracturia decouvrir &lt;exécuteur&gt; : révèle un Exécuteur (test, opérateurs seulement).</li>
 *   <li>/fracturia visiter &lt;dimension&gt; : marque une dimension comme visitée (test, opérateurs seulement).</li>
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
				.then(Commands.literal("decouvrir")
					.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
					.then(Commands.argument("executeur", StringArgumentType.word())
						.suggests((context, builder) -> SharedSuggestionProvider.suggest(
							Arrays.stream(CelestialExecutor.values()).map(CelestialExecutor::id), builder))
						.executes(FracturiaCommands::markDiscovered)))
				.then(Commands.literal("visiter")
					.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
					.then(Commands.argument("dimension", IdentifierArgument.id())
						.executes(FracturiaCommands::markVisited)))
				.then(Commands.literal("reinitialiser")
					.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
					.executes(FracturiaCommands::resetProgress)))
		);
	}

	private static int showProgress(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		PlayerProgress progress = FracturiaProgression.get(player);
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
		String discovered = Arrays.stream(CelestialExecutor.values())
			.filter(progress::hasDiscovered)
			.map(CelestialExecutor::id)
			.collect(Collectors.joining(", "));
		String visited = progress.visitedDimensions().stream()
			.map(Identifier::toString)
			.sorted()
			.collect(Collectors.joining(", "));
		context.getSource().sendSuccess(() -> Component.translatable("command.fracturia.progression.discovered",
			discovered.isEmpty() ? "-" : discovered), false);
		context.getSource().sendSuccess(() -> Component.translatable("command.fracturia.progression.visited",
			visited.isEmpty() ? "-" : visited), false);
		return 1;
	}

	private static int markDefeated(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		CelestialExecutor executor = executorArgument(context);
		FracturiaProgression.recordDefeat(player, executor);
		context.getSource().sendSuccess(() -> Component.translatable("command.fracturia.defeated", executor.id()), true);
		return 1;
	}

	private static int markDiscovered(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		CelestialExecutor executor = executorArgument(context);
		FracturiaProgression.recordDiscovery(player, executor);
		context.getSource().sendSuccess(() -> Component.translatable("command.fracturia.discovered", executor.id()), true);
		return 1;
	}

	private static int markVisited(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		Identifier dimension = IdentifierArgument.getId(context, "dimension");
		FracturiaProgression.recordVisit(player, dimension);
		context.getSource().sendSuccess(() -> Component.translatable("command.fracturia.visited", dimension.toString()), true);
		return 1;
	}

	private static CelestialExecutor executorArgument(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		String id = StringArgumentType.getString(context, "executeur");
		return Arrays.stream(CelestialExecutor.values())
			.filter(candidate -> candidate.id().equals(id))
			.findFirst()
			.orElseThrow(() -> UNKNOWN_EXECUTOR.create(id));
	}

	private static int resetProgress(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		FracturiaProgression.set(player, PlayerProgress.EMPTY);
		context.getSource().sendSuccess(() -> Component.translatable("command.fracturia.reset"), true);
		return 1;
	}
}
