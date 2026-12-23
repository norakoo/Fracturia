package com.norako.fracturia.dimension.sift.block;

import com.norako.fracturia.registry.FracturiaBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Plante du Sift : elle pousse sur la Moussonge et l'Échorite, en plus des terres habituelles.
 */
public class SiftPlantBlock extends VegetationBlock {
	public SiftPlantBlock(BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Override
	protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
		return state.is(FracturiaBlocks.DREAMMOSS) || state.is(FracturiaBlocks.ECHORITE) || super.mayPlaceOn(state, level, pos);
	}
}
