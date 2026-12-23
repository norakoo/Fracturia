package com.norako.fracturia.dimension.sift.portal;

import com.norako.fracturia.dimension.sift.ritual.SiftRituals;
import com.norako.fracturia.registry.FracturiaBlocks;
import com.norako.fracturia.registry.FracturiaDimensions;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Relie le portail d'une Ancient City à une tête de Warden du Sift, toujours dans un Singer's Meadow.
 */
public final class SiftPassage {
	private SiftPassage() {
	}

	/** L'arrivée d'une entité qui a traversé la membrane, ou rien si elle ne peut pas passer. */
	public static @Nullable TeleportTransition destination(ServerLevel level, Entity entity, BlockPos entry) {
		ServerLevel overworld = level.getServer().getLevel(Level.OVERWORLD);
		ServerLevel sift = level.getServer().getLevel(FracturiaDimensions.THE_SIFT);
		if (overworld == null || sift == null || !isMembrane(level, entry)) {
			return null;
		}
		if (level == sift) {
			return toAncientCity(overworld, entity, entry);
		}
		return level == overworld ? toSift(overworld, sift, entry) : null;
	}

	/** Au premier passage, choisit l'endroit et y dresse la tête. Elle est aussi refaite si le Sift a été effacé. */
	private static @Nullable TeleportTransition toSift(ServerLevel overworld, ServerLevel sift, BlockPos entry) {
		SiftLinks links = SiftLinks.get(overworld);
		Optional<SiftLinks.Route> known = links.fromCity(entry);
		if (known.isPresent() && isMembrane(sift, known.get().sift().first())) {
			return arrival(sift, known.get().sift());
		}
		known.ifPresent(links::remove);
		SiftGate city = SiftRituals.openGateAt(overworld, entry).orElse(null);
		SiftPortalSite site = SiftPortalSite.find(sift, entry, links.siftGates());
		if (city == null || site == null) {
			return null;
		}
		SiftGate gate = SiftWardenHead.build(sift, site.base(), site.front());
		links.add(new SiftLinks.Route(city, gate));
		return arrival(sift, gate);
	}

	/** Retrouve la cité d'où vient le portail. Si elle n'existe plus, le joueur revient à son point d'apparition. */
	private static @Nullable TeleportTransition toAncientCity(ServerLevel overworld, Entity entity, BlockPos entry) {
		Optional<SiftGate> city = SiftLinks.get(overworld).fromSift(entry).map(SiftLinks.Route::city)
			.filter(gate -> isMembrane(overworld, gate.first()))
			// Les premiers portails du Sift étaient à la verticale de leur cité.
			.or(() -> SiftRituals.openGateAt(overworld, entry));
		if (city.isPresent()) {
			return arrival(overworld, city.get());
		}
		return entity instanceof ServerPlayer player ? TeleportTransition.createDefault(player, TeleportTransition.DO_NOTHING) : null;
	}

	private static boolean isMembrane(ServerLevel level, BlockPos pos) {
		return level.getBlockState(pos).is(FracturiaBlocks.SIFT_MEMBRANE);
	}

	/** Au milieu de la membrane, le regard tourné vers la sortie. */
	private static TeleportTransition arrival(ServerLevel level, SiftGate gate) {
		Vec3 position = gate.middle();
		return new TeleportTransition(level, position, Vec3.ZERO, gate.front().toYRot(), 0.0F, arrived -> {
			arrived.placePortalTicket(BlockPos.containing(position));
			level.playSound(null, position.x, position.y, position.z, SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.PLAYERS, 1.0F, 0.6F);
		});
	}
}
