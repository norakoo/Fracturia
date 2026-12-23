package com.norako.fracturia.dimension.sift.block;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Morceau d'une plante géante du Sift, tige ou tête. Il tient aussi sur la tige de sa plante.
 */
public final class GiantPlantBlock extends LuminousPlantBlock {
	private final Supplier<Block> stem;

	public GiantPlantBlock(Supplier<Block> stem, int width, BlockBehaviour.Properties properties) {
		super(width, 16, properties);
		this.stem = stem;
	}

	@Override
	protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
		return state.is(stem.get()) || super.mayPlaceOn(state, level, pos);
	}
}
