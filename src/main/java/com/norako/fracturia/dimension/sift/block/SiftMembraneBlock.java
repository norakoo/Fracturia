package com.norako.fracturia.dimension.sift.block;

import com.norako.fracturia.dimension.sift.portal.SiftPassage;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Membrane turquoise lumineuse qui remplit le cadre des Ancient Cities quand la mélodie est réussie.
 * Y rester quelques secondes fait passer dans le Sift, ou en revenir.
 */
public final class SiftMembraneBlock extends Block implements Portal {
	/** Temps à passer dans la membrane pour traverser. */
	public static final int CROSSING_TICKS = 80;
	/** Axe dans lequel la membrane s'étend. */
	public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
	/** Le motif de la membrane couvre 8x4 blocs : chaque bloc sait quel morceau il affiche. */
	private static final int PATTERN_WIDTH = 8;
	private static final int PATTERN_HEIGHT = 4;
	public static final IntegerProperty COLUMN = IntegerProperty.create("column", 0, PATTERN_WIDTH - 1);
	public static final IntegerProperty ROW = IntegerProperty.create("row", 0, PATTERN_HEIGHT - 1);
	/** Côtés où la membrane s'arrête : ils brillent. « start » est à l'ouest ou au nord, « end » à l'est ou au sud. */
	public static final BooleanProperty TOP = BooleanProperty.create("top");
	public static final BooleanProperty BOTTOM = BooleanProperty.create("bottom");
	public static final BooleanProperty START = BooleanProperty.create("start");
	public static final BooleanProperty END = BooleanProperty.create("end");
	private static final Map<Direction.Axis, VoxelShape> SHAPES = Shapes.rotateHorizontalAxis(Block.column(4.0, 16.0, 0.0, 16.0));

	public SiftMembraneBlock(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X).setValue(COLUMN, 0).setValue(ROW, 0)
			.setValue(TOP, false).setValue(BOTTOM, false).setValue(START, false).setValue(END, false));
	}

	/** L'état à placer ici pour que le motif et les bords continuent ceux des blocs voisins. */
	public BlockState stateAt(LevelReader level, BlockPos pos, Direction.Axis axis) {
		BlockState state = defaultBlockState()
			.setValue(AXIS, axis)
			.setValue(COLUMN, Math.floorMod(pos.get(axis), PATTERN_WIDTH))
			.setValue(ROW, Math.floorMod(pos.getY(), PATTERN_HEIGHT));
		for (Direction side : Direction.values()) {
			state = withEdge(state, side, level.getBlockState(pos.relative(side)));
		}
		return state;
	}

	private BlockState withEdge(BlockState state, Direction side, BlockState neighbour) {
		boolean edge = !neighbour.is(this);
		if (side.getAxis() == Direction.Axis.Y) {
			return state.setValue(side == Direction.UP ? TOP : BOTTOM, edge);
		}
		return side.getAxis() == state.getValue(AXIS)
			? state.setValue(side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? END : START, edge)
			: state;
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
		Direction direction, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
		return withEdge(state, direction, neighbourState);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(AXIS, COLUMN, ROW, TOP, BOTTOM, START, END);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES.get(state.getValue(AXIS));
	}

	@Override
	protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean precise) {
		if (entity.canUsePortal(false)) {
			entity.setAsInsidePortal(this, pos);
		}
	}

	@Override
	public int getPortalTransitionTime(ServerLevel level, Entity entity) {
		return CROSSING_TICKS;
	}

	@Override
	public @Nullable TeleportTransition getPortalDestination(ServerLevel level, Entity entity, BlockPos entry) {
		return SiftPassage.destination(level, entity, entry);
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (random.nextInt(400) == 0) {
			level.playLocalSound(pos, SoundEvents.PORTAL_AMBIENT, SoundSource.BLOCKS, 0.5F, 0.5F + random.nextFloat() * 0.2F, false);
		}
		if (random.nextInt(5) == 0) {
			double side = random.nextBoolean() ? 0.7 : 0.3;
			boolean alongX = state.getValue(AXIS) == Direction.Axis.X;
			double x = pos.getX() + (alongX ? random.nextDouble() : side);
			double z = pos.getZ() + (alongX ? side : random.nextDouble());
			double drift = (side - 0.5) * 0.15;
			level.addParticle(random.nextInt(3) == 0 ? ParticleTypes.WAX_ON : ParticleTypes.END_ROD, x, pos.getY() + random.nextDouble(), z, alongX ? 0.0 : drift, 0.01, alongX ? drift : 0.0);
		}
	}

	@Override
	protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
		return ItemStack.EMPTY;
	}
}
