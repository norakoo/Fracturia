package com.norako.fracturia.dimension.sift.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Un des 8 socles de l'autel du Sift, placés dans la salle du portail des Ancient Cities.
 * Il est éteint au départ, puis le rituel l'active : sa texture change avec son état.
 */
public final class SonorousDeepslateBlock extends Block {
	public static final BooleanProperty ACTIVATED = BooleanProperty.create("activated");

	public SonorousDeepslateBlock(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(ACTIVATED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(ACTIVATED);
	}
}
