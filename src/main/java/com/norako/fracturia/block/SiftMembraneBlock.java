package com.norako.fracturia.block;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Membrane turquoise et noire qui remplit le cadre des Ancient Cities quand la mélodie est réussie.
 */
public final class SiftMembraneBlock extends Block {
	/** Axe dans lequel la membrane s'étend. */
	public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
	/** Le motif de la membrane couvre 4x4 blocs : chaque bloc sait quel morceau il affiche. */
	private static final int PATTERN_SIZE = 4;
	public static final IntegerProperty COLUMN = IntegerProperty.create("column", 0, PATTERN_SIZE - 1);
	public static final IntegerProperty ROW = IntegerProperty.create("row", 0, PATTERN_SIZE - 1);
	private static final Map<Direction.Axis, VoxelShape> SHAPES = Shapes.rotateHorizontalAxis(Block.column(4.0, 16.0, 0.0, 16.0));

	public SiftMembraneBlock(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X).setValue(COLUMN, 0).setValue(ROW, 0));
	}

	/** L'état à placer ici pour que le motif continue celui des blocs voisins. */
	public BlockState stateAt(BlockPos pos, Direction.Axis axis) {
		return defaultBlockState()
			.setValue(AXIS, axis)
			.setValue(COLUMN, Math.floorMod(pos.get(axis), PATTERN_SIZE))
			.setValue(ROW, Math.floorMod(pos.getY(), PATTERN_SIZE));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(AXIS, COLUMN, ROW);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES.get(state.getValue(AXIS));
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (random.nextInt(400) == 0) {
			level.playLocalSound(pos, SoundEvents.PORTAL_AMBIENT, SoundSource.BLOCKS, 0.5F, 0.5F + random.nextFloat() * 0.2F, false);
		}
		if (random.nextInt(12) == 0) {
			double side = random.nextBoolean() ? 0.7 : 0.3;
			boolean alongX = state.getValue(AXIS) == Direction.Axis.X;
			double x = pos.getX() + (alongX ? random.nextDouble() : side);
			double z = pos.getZ() + (alongX ? side : random.nextDouble());
			double drift = (side - 0.5) * 0.15;
			level.addParticle(ParticleTypes.SCULK_SOUL, x, pos.getY() + random.nextDouble(), z, alongX ? 0.0 : drift, 0.01, alongX ? drift : 0.0);
		}
	}

	@Override
	protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
		return ItemStack.EMPTY;
	}
}
