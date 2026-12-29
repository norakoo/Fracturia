package com.norako.fracturia.dimension.sift.entity.echo_golem;

import com.norako.fracturia.dimension.sift.ritual.SiftRituals;
import com.norako.fracturia.registry.FracturiaAttachments;
import com.norako.fracturia.registry.FracturiaTags;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;

/**
 * Le refuge que forment les Echo Golems sauvages : les créatures hostiles restent à distance et n'y attaquent personne.
 * Les boss, et les créatures qu'ils appellent, l'ignorent. C'est aussi ici que les golems entendent la corne.
 */
public final class EchoRefuge {
	/** Taille du refuge autour de chaque golem, en blocs. */
	static final double RANGE = 10.0;
	private static final double HORN_RANGE = 16.0;

	/** Tous les golems chargés : bien plus rapide que de les chercher autour de chaque créature. */
	private static final Set<WildEchoGolem> GOLEMS = new HashSet<>();

	private EchoRefuge() {
	}

	public static void register() {
		ServerEntityEvents.ENTITY_LOAD.register(EchoRefuge::onLoad);
		ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
			if (entity instanceof WildEchoGolem golem) {
				GOLEMS.remove(golem);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> GOLEMS.clear());
		UseItemCallback.EVENT.register(EchoRefuge::onUseItem);
	}

	private static void onLoad(Entity entity, ServerLevel level) {
		if (entity instanceof WildEchoGolem golem) {
			GOLEMS.add(golem);
		} else if (entity instanceof PathfinderMob mob && fears(mob)) {
			mob.getGoalSelector().addGoal(1, new AvoidEchoGolemGoal(mob));
		}
	}

	private static boolean fears(Mob mob) {
		return mob instanceof Enemy && !mob.is(FracturiaTags.IGNORES_ECHO_GOLEMS);
	}

	/** Le golem qui protège cet endroit, le plus proche s'il y en a plusieurs. */
	static @Nullable WildEchoGolem guardian(Entity visitor) {
		WildEchoGolem nearest = null;
		double best = RANGE * RANGE;
		for (WildEchoGolem golem : GOLEMS) {
			double distance = golem.level() == visitor.level() ? golem.distanceToSqr(visitor) : Double.MAX_VALUE;
			if (distance < best && golem.isAlive() && !golem.action().isHiding()) {
				nearest = golem;
				best = distance;
			}
		}
		return nearest;
	}

	/** Vrai si cette créature ne peut pas attaquer cette cible, à l'abri près d'un golem. Frappée par elle, elle peut se défendre. */
	public static boolean protects(Mob attacker, LivingEntity target) {
		return !GOLEMS.isEmpty() && !attacker.level().isClientSide() && fears(attacker) && !isSummoned(attacker)
			&& attacker.getLastHurtByMob() != target && guardian(target) != null;
	}

	/** Appelée par un boss, elle se bat jusqu'au bout. */
	static boolean isSummoned(Mob mob) {
		return mob.hasAttached(FracturiaAttachments.SUMMONED_AT);
	}

	private static InteractionResult onUseItem(Player player, Level level, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!level.isClientSide() && !player.isSpectator() && SiftRituals.isSingHorn(stack) && !player.getCooldowns().isOnCooldown(stack)) {
			for (WildEchoGolem golem : GOLEMS) {
				if (golem.level() == level && golem.isAlive() && !golem.action().isHiding() && golem.distanceToSqr(player) <= HORN_RANGE * HORN_RANGE) {
					golem.hearHorn();
				}
			}
		}
		return InteractionResult.PASS;
	}
}
