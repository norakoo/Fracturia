package com.norako.fracturia.dimension.sift.entity.seedling;

import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.phys.Vec3;

/** Quand il se promène, il enchaîne les petits bonds, comme un lapin. En chasse ou dans l'eau, il se déplace normalement. */
final class SeedlingMoveControl extends MoveControl<Seedling> {
	/** Longueur d'un bond, en blocs. */
	private static final double MIN_LENGTH = 0.5;
	private static final double MAX_LENGTH = 1.0;

	SeedlingMoveControl(Seedling seedling) {
		super(seedling);
	}

	/** Dès qu'il a une cible, il cesse de bondir : il faut être au sol pour se lancer à sa poursuite. */
	@Override
	public void tick() {
		boolean hopping = mob.action() == SeedlingAction.HOP;
		if (!hopping && (operation != Operation.MOVE_TO || mob.isAggressive() || mob.isInWater())) {
			super.tick();
			return;
		}
		operation = Operation.WAIT;
		mob.setSpeed(0.0F);
		if (mob.onGround() && mob.getTarget() == null && mob.action() == SeedlingAction.NONE) {
			hop();
		}
	}

	private void hop() {
		Vec3 way = new Vec3(wantedX - mob.getX(), 0.0, wantedZ - mob.getZ());
		double distance = way.length();
		if (distance > MIN_SPEED) {
			Vec3 landing = mob.position().add(way.scale(Math.clamp(distance, MIN_LENGTH, MAX_LENGTH) / distance));
			mob.hop(landing, wantedY - mob.getY() > mob.maxUpStep());
		}
	}
}
