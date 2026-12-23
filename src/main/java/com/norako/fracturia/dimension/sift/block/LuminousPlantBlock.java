package com.norako.fracturia.dimension.sift.block;

import com.norako.fracturia.registry.FracturiaEnvironmentAttributes;
import com.norako.fracturia.registry.FracturiaParticles;
import java.util.function.ToIntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Plante lumineuse du Sift. Elle s'éveille pendant l'Endurance et brille alors plus fort.
 * Elle lâche des étincelles quand on marche dedans.
 */
public class LuminousPlantBlock extends SiftPlantBlock {
	public static final BooleanProperty AWAKE = HangingSoulwillowLeavesBlock.AWAKE;
	private static final int SPARK_CHANCE = 4;
	/** En dessous de cette vitesse, on considère que l'entité ne bouge pas. */
	private static final double MOVING = 0.003;

	public LuminousPlantBlock(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(AWAKE, false));
	}

	public static ToIntFunction<BlockState> light(int calm, int awake) {
		return state -> state.getValue(AWAKE) ? awake : calm;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(AWAKE);
	}

	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		boolean awake = level.environmentAttributes().getValue(FracturiaEnvironmentAttributes.SOULS_AWAKE, pos);
		if (state.getValue(AWAKE) != awake) {
			level.setBlock(pos, state.setValue(AWAKE, awake), Block.UPDATE_CLIENTS);
		}
	}

	@Override
	protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean precise) {
		RandomSource random = level.getRandom();
		if (level.isClientSide() && entity.getDeltaMovement().horizontalDistanceSqr() > MOVING && random.nextInt(SPARK_CHANCE) == 0) {
			level.addParticle(FracturiaParticles.SIFT_MOTE, pos.getX() + random.nextDouble(), pos.getY() + 0.3 + random.nextDouble() * 0.5,
				pos.getZ() + random.nextDouble(), 0.0, 0.06, 0.0);
		}
	}
}
