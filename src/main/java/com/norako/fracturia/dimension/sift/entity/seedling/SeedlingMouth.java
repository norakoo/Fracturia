package com.norako.fracturia.dimension.sift.entity.seedling;

import com.norako.fracturia.dimension.sift.entity.SiftCreature;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * La gueule du Seedling : il avale une partie des projectiles qui arrivent de face, puis doit digérer avant de recommencer.
 * Les tridents ne sont pas perdus, il les garde jusqu'à sa mort.
 */
final class SeedlingMouth {
	/** Temps de digestion après une bouchée. */
	private static final int DIGESTION = 60;
	/** Il voit venir un projectile ce nombre de ticks à l'avance : le temps d'ouvrir la gueule. */
	private static final int FORESIGHT = 7;
	/** Distance à laquelle il guette, un peu plus que ce que parcourt une flèche dans ce temps. */
	private static final double WATCH_RANGE = 24.0;
	private static final double MIN_SPEED = 0.2;
	/** Écart accepté entre sa trajectoire et l'avant du Seedling : environ 70 degrés de chaque côté. */
	private static final double FRONT = 0.35;

	/** Chances sur cent qu'il gobe un projectile. Les autres le touchent normalement. */
	private static final int APPETITE = 50;

	private final Seedling seedling;
	private final List<ItemStack> tridents = new ArrayList<>();
	private int digestion;

	SeedlingMouth(Seedling seedling) {
		this.seedling = seedling;
	}

	void tick() {
		if (digestion > 0) {
			digestion--;
		}
	}

	boolean canSwallow(Projectile projectile) {
		SeedlingAction action = seedling.action();
		return digestion == 0 && seedling.isAlive() && action != SeedlingAction.STUN && action != SeedlingAction.BITE
			&& !(projectile instanceof FishingHook) && !(projectile.getOwner() instanceof SiftCreature) && isInFront(projectile) && isTempting(projectile);
	}

	/** Le hasard vient des identifiants : la réponse reste la même pour un projectile donné, de loin comme à l'impact. */
	private boolean isTempting(Projectile projectile) {
		return Math.floorMod(projectile.getUUID().hashCode() ^ seedling.getUUID().hashCode(), 100) < APPETITE;
	}

	/** Vrai si un projectile qu'il peut avaler va le toucher dans un instant. */
	boolean seesProjectile(ServerLevel level) {
		return digestion == 0
			&& !level.getEntitiesOfClass(Projectile.class, seedling.getBoundingBox().inflate(WATCH_RANGE), projectile -> isIncoming(projectile) && canSwallow(projectile)).isEmpty();
	}

	void swallow(Projectile projectile) {
		if (projectile instanceof ThrownTrident trident && trident.pickup == AbstractArrow.Pickup.ALLOWED) {
			tridents.add(trident.getPickupItemStackOrigin().copy());
		}
		projectile.discard();
		digestion = DIGESTION;
		seedling.begin(SeedlingAction.SWALLOW);
	}

	boolean isHoldingTrident() {
		return !tridents.isEmpty();
	}

	void dropTridents(ServerLevel level) {
		tridents.forEach(trident -> seedling.spawnAtLocation(level, trident));
		tridents.clear();
	}

	void save(ValueOutput output) {
		output.putInt("Digestion", digestion);
		if (!tridents.isEmpty()) {
			output.store("Tridents", ItemStack.CODEC.listOf(), tridents);
		}
	}

	void load(ValueInput input) {
		digestion = input.getIntOr("Digestion", 0);
		tridents.clear();
		input.read("Tridents", ItemStack.CODEC.listOf()).ifPresent(tridents::addAll);
	}

	private boolean isInFront(Projectile projectile) {
		Vec3 flight = projectile.getDeltaMovement();
		return flight.lengthSqr() > MIN_SPEED * MIN_SPEED
			&& flight.normalize().dot(Vec3.directionFromRotation(0.0F, seedling.yBodyRot)) < -FRONT;
	}

	private boolean isIncoming(Projectile projectile) {
		Vec3 start = projectile.position();
		double fall = projectile.getGravity() * FORESIGHT * FORESIGHT / 2.0;
		Vec3 end = start.add(projectile.getDeltaMovement().scale(FORESIGHT)).subtract(0.0, fall, 0.0);
		AABB body = seedling.getBoundingBox().inflate(projectile.getPickRadius() + 0.3);
		return body.clip(start, end).isPresent() && seedling.hasLineOfSight(projectile);
	}
}
