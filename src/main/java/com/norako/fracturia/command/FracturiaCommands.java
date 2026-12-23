package com.norako.fracturia.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.norako.fracturia.corruption.Corruption;
import com.norako.fracturia.dimension.sift.ritual.SiftRituals;
import com.norako.fracturia.dimension.sift.soul.Souls;
import com.norako.fracturia.lore.CelestialExecutor;
import com.norako.fracturia.progression.FracturiaProgression;
import com.norako.fracturia.progression.PlayerProgress;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.EntityHitResult;

/**
 * Commandes de Fracturia.
 *
 * <ul>
 *   <li>/fracturia progression : affiche la progression du joueur.</li>
 *   <li>/fracturia vaincre &lt;exécuteur&gt; : marque un Exécuteur comme vaincu (test, opérateurs seulement).</li>
 *   <li>/fracturia decouvrir &lt;exécuteur&gt; : révèle un Exécuteur (test, opérateurs seulement).</li>
 *   <li>/fracturia visiter &lt;dimension&gt; : marque une dimension comme visitée (test, opérateurs seulement).</li>
 *   <li>/fracturia reinitialiser : remet la progression à zéro (test, opérateurs seulement).</li>
 *   <li>/fracturia corrompre [cibles] : corrompt la créature visée, ou les cibles (test, opérateurs seulement).</li>
 *   <li>/fracturia ames &lt;nombre&gt; : remplit la lanterne à âmes (test, opérateurs seulement).</li>
 *   <li>/fracturia melodie : affiche la mélodie de l'autel du Sift le plus proche (test, opérateurs seulement).</li>
 * </ul>
 */
public final class FracturiaCommands {
	private static final DynamicCommandExceptionType UNKNOWN_EXECUTOR = new DynamicCommandExceptionType(
		id -> Component.translatable("command.fracturia.unknown_executor", id)
	);
	private static final SimpleCommandExceptionType NO_MOB_IN_SIGHT = new SimpleCommandExceptionType(
		Component.translatable("command.fracturia.corrupt.no_target")
	);
	private static final SimpleCommandExceptionType NO_MELODY = new SimpleCommandExceptionType(
		Component.translatable("command.fracturia.melody.none")
	);
	private static final double CORRUPT_RANGE = 20.0;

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
				.then(Commands.literal("corrompre")
					.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
					.executes(context -> corrupt(context, List.of(mobInSight(context))))
					.then(Commands.argument("cibles", EntityArgument.entities())
						.executes(context -> corrupt(context, EntityArgument.getEntities(context, "cibles")))))
				.then(Commands.literal("melodie")
					.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
					.executes(FracturiaCommands::showMelody))
				.then(Commands.literal("ames")
					.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
					.then(Commands.argument("nombre", IntegerArgumentType.integer(0))
						.executes(FracturiaCommands::setSouls)))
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

	private static Entity mobInSight(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		if (ProjectileUtil.getHitResultOnViewVector(player, Mob.class::isInstance, CORRUPT_RANGE) instanceof EntityHitResult hit) {
			return hit.getEntity();
		}
		throw NO_MOB_IN_SIGHT.create();
	}

	private static int corrupt(CommandContext<CommandSourceStack> context, Collection<? extends Entity> targets) {
		CommandSourceStack source = context.getSource();
		int corrupted = 0;
		for (Entity target : targets) {
			if (target instanceof Mob mob && Corruption.corrupt(mob)) {
				corrupted++;
				source.sendSuccess(() -> Component.translatable("command.fracturia.corrupt.success",
					mob.getDisplayName(), stat(mob.getMaxHealth()), stat(mob.getAttributeValue(Attributes.ARMOR)),
					mob.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE)
						? stat(mob.getAttributeValue(Attributes.ATTACK_DAMAGE)) : "-"), true);
			} else {
				source.sendFailure(Component.translatable(Corruption.isCorrupted(target)
					? "command.fracturia.corrupt.already" : "command.fracturia.corrupt.impossible", target.getDisplayName()));
			}
		}
		return corrupted;
	}

	private static String stat(double value) {
		return String.format(Locale.ROOT, "%.1f", value);
	}

	/** Les blocs sont numérotés de 1 à 8, de gauche à droite face au cadre. */
	private static int showMelody(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		String melody = SiftRituals.melodyNear(player.level(), player.blockPosition()).orElseThrow(NO_MELODY::create).stream()
			.map(slot -> String.valueOf(slot + 1))
			.collect(Collectors.joining(" "));
		context.getSource().sendSuccess(() -> Component.translatable("command.fracturia.melody", melody), false);
		return 1;
	}

	private static int setSouls(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		int souls = Souls.set(player, IntegerArgumentType.getInteger(context, "nombre"));
		context.getSource().sendSuccess(() -> Component.translatable("command.fracturia.souls", souls, Souls.get(player).capacity()), true);
		return 1;
	}

	private static int resetProgress(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		FracturiaProgression.set(player, PlayerProgress.EMPTY);
		context.getSource().sendSuccess(() -> Component.translatable("command.fracturia.reset"), true);
		return 1;
	}
}
