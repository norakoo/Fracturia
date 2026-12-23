package com.norako.fracturia.dimension.sift.ichor;

import com.norako.fracturia.registry.FracturiaBlocks;
import com.norako.fracturia.registry.FracturiaFluids;
import com.norako.fracturia.registry.FracturiaItems;
import com.norako.fracturia.registry.FracturiaParticles;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;

/**
 * L'ichor, le liquide irisé des bassins du Sift. On y nage comme dans l'eau (étiquette minecraft:water),
 * mais il coule plus lentement et ne se régénère pas. Son effet sur les âmes est dans {@link IchorTouch}.
 */
public abstract class IchorFluid extends FlowingFluid {
	private static final int MOTE_CHANCE = 40;

	@Override
	public Fluid getFlowing() {
		return FracturiaFluids.FLOWING_ICHOR;
	}

	@Override
	public Fluid getSource() {
		return FracturiaFluids.ICHOR;
	}

	@Override
	public Item getBucket() {
		return FracturiaItems.ICHOR_BUCKET;
	}

	@Override
	public boolean isSame(Fluid other) {
		return other == FracturiaFluids.ICHOR || other == FracturiaFluids.FLOWING_ICHOR;
	}

	/** Des poussières lumineuses s'échappent de la surface. */
	@Override
	public void animateTick(Level level, BlockPos pos, FluidState state, RandomSource random) {
		if (random.nextInt(MOTE_CHANCE) == 0 && level.getBlockState(pos.above()).isAir()) {
			level.addParticle(FracturiaParticles.SIFT_MOTE, pos.getX() + random.nextDouble(), pos.getY() + 1.0, pos.getZ() + random.nextDouble(),
				0.0, 0.03, 0.0);
		}
	}

	@Override
	protected boolean canConvertToSource(ServerLevel level) {
		return false;
	}

	@Override
	protected void beforeDestroyingBlock(LevelAccessor level, BlockPos pos, BlockState state) {
		BlockEntity blockEntity = state.hasBlockEntity() ? level.getBlockEntity(pos) : null;
		Block.dropResources(state, level, pos, blockEntity);
	}

	@Override
	protected int getSlopeFindDistance(LevelReader level) {
		return 3;
	}

	@Override
	protected int getDropOff(LevelReader level) {
		return 2;
	}

	@Override
	public int getTickDelay(LevelReader level) {
		return 10;
	}

	@Override
	protected boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, Fluid other, Direction direction) {
		return false;
	}

	@Override
	protected float getExplosionResistance() {
		return 100.0F;
	}

	@Override
	protected BlockState createLegacyBlock(FluidState state) {
		return FracturiaBlocks.ICHOR.defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(state));
	}

	@Override
	public Optional<SoundEvent> getPickupSound() {
		return Optional.of(SoundEvents.BUCKET_FILL);
	}

	public static final class Flowing extends IchorFluid {
		@Override
		protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> builder) {
			super.createFluidStateDefinition(builder);
			builder.add(LEVEL);
		}

		@Override
		public int getAmount(FluidState state) {
			return state.getValue(LEVEL);
		}

		@Override
		public boolean isSource(FluidState state) {
			return false;
		}
	}

	public static final class Source extends IchorFluid {
		@Override
		public int getAmount(FluidState state) {
			return 8;
		}

		@Override
		public boolean isSource(FluidState state) {
			return true;
		}
	}
}
