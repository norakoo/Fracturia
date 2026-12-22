package com.norako.fracturia.dimension.sift.block;

import com.norako.fracturia.registry.FracturiaEnvironmentAttributes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HangingMossBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Rideau de Saulâme. Il s'éveille pendant l'Endurance : il brille alors beaucoup plus fort.
 * L'éveil passe d'un rideau à l'autre, pour que la lueur parcoure l'arbre comme une vague.
 */
public final class HangingSoulwillowLeavesBlock extends HangingMossBlock {
	public static final BooleanProperty AWAKE = BooleanProperty.create("awake");
	private static final int CALM_LIGHT = 4;
	private static final int AWAKE_LIGHT = 11;
	private static final int WAVE_RANGE = 4;
	/** Durée, en ticks, que met la vague pour avancer d'un bloc. */
	private static final int WAVE_DELAY = 6;
	private static final int PARTICLE_CHANCE = 30;

	public HangingSoulwillowLeavesBlock(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(AWAKE, false));
	}

	public static int light(BlockState state) {
		return state.getValue(AWAKE) ? AWAKE_LIGHT : CALM_LIGHT;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(AWAKE);
	}

	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		followTide(level, pos);
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		super.tick(state, level, pos, random);
		if (level.getBlockState(pos).is(this)) {
			followTide(level, pos);
		}
	}

	/** Éveille ou endort tout le rideau selon la marée, puis prévient les rideaux voisins. */
	private void followTide(ServerLevel level, BlockPos pos) {
		boolean awake = level.environmentAttributes().getValue(FracturiaEnvironmentAttributes.SOULS_AWAKE, pos);
		if (level.getBlockState(pos).getValue(AWAKE) == awake) {
			return;
		}
		BlockPos tip = getTip(level, pos);
		BlockPos.MutableBlockPos cursor = tip.mutable();
		for (BlockState part = level.getBlockState(cursor); part.is(this); part = level.getBlockState(cursor)) {
			level.setBlock(cursor, part.setValue(AWAKE, awake), Block.UPDATE_CLIENTS);
			cursor.move(0, 1, 0);
		}
		BlockPos reach = new BlockPos(WAVE_RANGE, WAVE_RANGE, WAVE_RANGE);
		level.findBlocksIn(tip.subtract(reach), tip.offset(reach))
			.filterState(other -> other.is(this) && other.getValue(TIP) && other.getValue(AWAKE) != awake)
			.forEach((other, otherState) -> level.scheduleTick(other.immutable(), this, 1 + (int) (Math.sqrt(tip.distSqr(other)) * WAVE_DELAY)));
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (state.getValue(AWAKE) && state.getValue(TIP) && random.nextInt(PARTICLE_CHANCE) == 0) {
			level.addParticle(ParticleTypes.GLOW, pos.getX() + random.nextDouble(), pos.getY(), pos.getZ() + random.nextDouble(), 0.0, 0.02, 0.0);
		}
	}
}
