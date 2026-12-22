package com.norako.fracturia.dimension.sift.block;

import com.norako.fracturia.dimension.sift.ritual.SiftRituals;
import com.norako.fracturia.registry.FracturiaBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Bloc musical des âmes. Il se pose sur une ardoise sonore allumée, y reste si elle s'éteint,
 * et joue toujours la note de cette ardoise : contrairement au bloc de base, il ne s'accorde pas.
 */
public final class SoulNoteBlock extends Block {
	public SoulNoteBlock(BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		BlockState below = level.getBlockState(pos.below());
		return below.is(FracturiaBlocks.SONOROUS_DEEPSLATE) && below.getValue(SonorousDeepslateBlock.ACTIVATED);
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
		Direction direction, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
		return level.getBlockState(pos.below()).is(FracturiaBlocks.SONOROUS_DEEPSLATE)
			? super.updateShape(state, level, ticks, pos, direction, neighbourPos, neighbourState, random)
			: Blocks.AIR.defaultBlockState();
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		if (level instanceof ServerLevel serverLevel) {
			SiftRituals.onNotePlaced(serverLevel, pos.below());
		}
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (level instanceof ServerLevel serverLevel) {
			SiftRituals.onNotePlayed(serverLevel, pos.below());
		}
		return InteractionResult.SUCCESS;
	}
}
