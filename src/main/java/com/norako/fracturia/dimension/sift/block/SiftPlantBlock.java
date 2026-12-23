package com.norako.fracturia.dimension.sift.block;

import com.norako.fracturia.registry.FracturiaBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Plante du Sift : elle pousse sur la Moussonge et l'Échorite, en plus des terres habituelles.
 */
public class SiftPlantBlock extends VegetationBlock {
	private final VoxelShape shape;

	/** width et height : la taille de la zone de sélection, en pixels. */
	public SiftPlantBlock(int width, int height, BlockBehaviour.Properties properties) {
		super(properties);
		shape = Block.column(width, 0.0, height);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return shape.move(state.getOffset(pos));
	}

	@Override
	protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
		return state.is(FracturiaBlocks.DREAMMOSS) || state.is(FracturiaBlocks.ECHORITE) || super.mayPlaceOn(state, level, pos);
	}
}
