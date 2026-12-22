package com.norako.fracturia.dimension.sift.block;

import com.norako.fracturia.registry.FracturiaBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LightEngine;

/**
 * Moussonge : l'herbe du Sift. Elle disparaît sous un bloc opaque, et gagne peu à peu l'échorite voisine.
 */
public final class DreammossBlock extends Block {
	private static final int MAX_LIGHT_DAMPENING = 15;
	private static final int SPREAD_CHANCE = 4;

	public DreammossBlock(BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (!canGrow(level, pos)) {
			level.setBlockAndUpdate(pos, FracturiaBlocks.ECHORITE.defaultBlockState());
			return;
		}
		if (random.nextInt(SPREAD_CHANCE) != 0) {
			return;
		}
		BlockPos target = pos.offset(random.nextInt(3) - 1, random.nextInt(5) - 3, random.nextInt(3) - 1);
		if (level.isLoaded(target) && level.getBlockState(target).is(FracturiaBlocks.ECHORITE) && canGrow(level, target)) {
			level.setBlockAndUpdate(target, state);
		}
	}

	/** Vrai si le bloc du dessus laisse passer un peu de lumière et n'est pas un liquide. */
	private boolean canGrow(ServerLevel level, BlockPos pos) {
		BlockState above = level.getBlockState(pos.above());
		return above.getFluidState().isEmpty()
			&& LightEngine.getLightDampeningInto(defaultBlockState(), above, Direction.UP, above.getLightDampening()) < MAX_LIGHT_DAMPENING;
	}
}
