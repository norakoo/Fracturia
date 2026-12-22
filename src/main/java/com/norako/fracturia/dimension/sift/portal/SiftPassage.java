package com.norako.fracturia.dimension.sift.portal;

import com.norako.fracturia.dimension.sift.block.SiftMembraneBlock;
import com.norako.fracturia.dimension.sift.ritual.SiftRituals;
import com.norako.fracturia.registry.FracturiaBlocks;
import com.norako.fracturia.registry.FracturiaDimensions;
import java.util.OptionalInt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.BlockUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Relie le portail d'une Ancient City à celui du Sift. Les deux ont les mêmes coordonnées horizontales :
 * seule la hauteur change.
 */
public final class SiftPassage {
	private static final int MAX_SIZE = 32;
	/** Distance gardée entre l'arrivée et les montants du cadre. */
	private static final double MARGIN = 0.5;

	private SiftPassage() {
	}

	/** L'arrivée d'une entité qui a traversé la membrane, ou rien si elle ne peut pas passer. */
	public static @Nullable TeleportTransition destination(ServerLevel level, Entity entity, BlockPos entry) {
		BlockState membrane = level.getBlockState(entry);
		if (!membrane.is(FracturiaBlocks.SIFT_MEMBRANE)) {
			return null;
		}
		Direction.Axis axis = membrane.getValue(SiftMembraneBlock.AXIS);
		return level.dimension() == FracturiaDimensions.THE_SIFT
			? toAncientCity(level, entity, entry, axis)
			: toSift(level, entity, entry, axis);
	}

	private static @Nullable TeleportTransition toSift(ServerLevel level, Entity entity, BlockPos entry, Direction.Axis axis) {
		ServerLevel sift = level.getServer().getLevel(FracturiaDimensions.THE_SIFT);
		if (sift == null) {
			return null;
		}
		BlockUtil.FoundRectangle opening = BlockUtil.getLargestRectangleAround(entry, axis, MAX_SIZE, Direction.Axis.Y, MAX_SIZE,
			pos -> level.getBlockState(pos).is(FracturiaBlocks.SIFT_MEMBRANE));
		int width = opening.axis1Size;
		OptionalInt existing = SiftPortalSite.findPortal(sift, opening.minCorner);
		BlockPos corner = opening.minCorner.atY(existing.orElseGet(() -> SiftPortalSite.chooseFloor(sift, opening.minCorner, width, axis)));
		BlockPos end = corner.relative(axis, width - 1).above(opening.axis2Size - 1);
		if (existing.isEmpty()) {
			SiftPortalSite.prepare(sift, corner, end, axis);
		}
		buildPortal(sift, corner, end, axis);
		if (existing.isEmpty()) {
			SiftPortalSite.connect(sift, corner, end);
		}
		return arrival(sift, entity, corner, end, axis);
	}

	/** Retrouve la cité dont le portail est au même endroit. Si elle n'existe plus, le joueur revient à son point d'apparition. */
	private static @Nullable TeleportTransition toAncientCity(ServerLevel sift, Entity entity, BlockPos entry, Direction.Axis axis) {
		ServerLevel overworld = sift.getServer().getLevel(Level.OVERWORLD);
		BoundingBox frame = overworld == null ? null : SiftRituals.openFrameAt(overworld, entry).orElse(null);
		if (frame != null) {
			BlockPos corner = new BlockPos(frame.minX(), frame.minY() + 1, frame.minZ()).relative(axis, 1);
			BlockPos end = new BlockPos(frame.maxX(), frame.maxY() - 1, frame.maxZ()).relative(axis, -1);
			return arrival(overworld, entity, corner, end, axis);
		}
		return entity instanceof ServerPlayer player ? TeleportTransition.createDefault(player, TeleportTransition.DO_NOTHING) : null;
	}

	/** Dans la membrane, à la même hauteur que le bas de l'ouverture. L'entité garde son regard et son élan. */
	private static TeleportTransition arrival(ServerLevel level, Entity entity, BlockPos corner, BlockPos end, Direction.Axis axis) {
		boolean alongX = axis == Direction.Axis.X;
		double x = alongX ? Mth.clamp(entity.getX(), corner.getX() + MARGIN, end.getX() + 1.0 - MARGIN) : corner.getX() + 0.5;
		double z = alongX ? corner.getZ() + 0.5 : Mth.clamp(entity.getZ(), corner.getZ() + MARGIN, end.getZ() + 1.0 - MARGIN);
		Vec3 position = new Vec3(x, corner.getY(), z);
		return new TeleportTransition(level, position, entity.getDeltaMovement(), entity.getYRot(), entity.getXRot(), arrived -> {
			arrived.placePortalTicket(BlockPos.containing(position));
			level.playSound(null, position.x, position.y, position.z, SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.PLAYERS, 1.0F, 0.6F);
		});
	}

	/** Dresse le portail du Sift, ou le répare s'il existe déjà. */
	private static void buildPortal(ServerLevel sift, BlockPos corner, BlockPos end, Direction.Axis axis) {
		for (BlockPos pos : BlockPos.betweenClosed(corner.relative(axis, -1).below(), end.relative(axis, 1).above())) {
			boolean inside = pos.getY() >= corner.getY() && pos.getY() <= end.getY()
				&& pos.get(axis) >= corner.get(axis) && pos.get(axis) <= end.get(axis);
			BlockState state = inside
				? FracturiaBlocks.SIFT_MEMBRANE.stateAt(sift, pos, axis)
				: Blocks.REINFORCED_DEEPSLATE.defaultBlockState();
			if (sift.getBlockState(pos) != state) {
				sift.setBlockAndUpdate(pos, state);
			}
		}
	}
}
