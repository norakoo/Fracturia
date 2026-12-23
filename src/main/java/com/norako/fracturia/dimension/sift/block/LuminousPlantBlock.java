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
import net.minecraft.world.phys.Vec3;

/**
 * Plante lumineuse du Sift. Elle s'éveille pendant l'Endurance et brille alors plus fort.
 * Elle lâche des étincelles quand on marche dedans.
 */
public class LuminousPlantBlock extends SiftPlantBlock {
	public static final BooleanProperty AWAKE = HangingSoulwillowLeavesBlock.AWAKE;
	private static final int SPARK_CHANCE = 2;
	private static final int SPARKS = 2;
	/** En dessous de cette vitesse au carré, on considère que l'entité ne bouge pas. */
	private static final double MOVING = 0.001;

	public LuminousPlantBlock(int width, int height, BlockBehaviour.Properties properties) {
		super(width, height, properties);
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
		if (!(level instanceof ServerLevel server) || level.getRandom().nextInt(SPARK_CHANCE) != 0) {
			return;
		}
		Vec3 movement = entity.isClientAuthoritative() ? entity.getKnownMovement() : entity.position().subtract(entity.oldPosition());
		if (movement.horizontalDistanceSqr() > MOVING) {
			RandomSource random = level.getRandom();
			for (int spark = 0; spark < SPARKS; spark++) {
				// Avec un nombre de zéro, les trois valeurs suivantes sont l'élan d'une seule particule.
				server.sendParticles(FracturiaParticles.SIFT_MOTE, entity.getRandomX(1.0), pos.getY() + 0.3 + random.nextDouble() * 0.7,
					entity.getRandomZ(1.0), 0, 0.0, 0.08, 0.0, 1.0);
			}
		}
	}
}
