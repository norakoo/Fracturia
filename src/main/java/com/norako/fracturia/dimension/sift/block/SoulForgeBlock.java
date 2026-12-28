package com.norako.fracturia.dimension.sift.block;

import com.norako.fracturia.dimension.sift.forge.SoulForgeMenu;
import com.norako.fracturia.registry.FracturiaParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * La Forge d'âmes : un socle de Somnolithe et un diapason en Résonite autour d'un cristal.
 * On y change la Résonite en Siftite, puis on accorde les pièces.
 */
public final class SoulForgeBlock extends HorizontalDirectionalBlock {
	private static final Component TITLE = Component.translatable("container.fracturia.soul_forge");
	private static final VoxelShape SHAPE = Shapes.or(Block.box(0.0, 0.0, 0.0, 16.0, 4.0, 16.0), Block.box(3.0, 4.0, 3.0, 13.0, 9.0, 13.0),
		Block.box(0.0, 9.0, 0.0, 16.0, 13.0, 16.0));

	public SoulForgeBlock(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return false;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!level.isClientSide()) {
			player.openMenu(state.getMenuProvider(level, pos));
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
		return new SimpleMenuProvider((id, inventory, player) -> new SoulForgeMenu(id, inventory, ContainerLevelAccess.create(level, pos)), TITLE);
	}

	/** Le cristal respire : quelques poussières de lumière, et parfois une petite flamme d'âme. */
	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		double x = pos.getX() + 0.5 + random.triangle(0.0, 0.3);
		double z = pos.getZ() + 0.5 + random.triangle(0.0, 0.3);
		if (random.nextInt(3) == 0) {
			level.addParticle(FracturiaParticles.SIFT_MOTE, x, pos.getY() + 1.0 + 0.5 * random.nextDouble(), z, 0.0, 0.01, 0.0);
		}
		if (random.nextInt(8) == 0) {
			level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, x, pos.getY() + 1.3, z, 0.0, 0.01, 0.0);
		}
	}
}
