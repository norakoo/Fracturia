package com.norako.fracturia.dimension.sift.block;

import com.norako.fracturia.dimension.sift.entity.humbler_imago.HumblerImago;
import com.norako.fracturia.dimension.sift.soul.Souls;
import com.norako.fracturia.registry.FracturiaEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * L'autel du terrier : on y verse des âmes pour réveiller l'Humbler Imago, qui sort de terre devant lui.
 * Il ne sert qu'une fois : le trou est rebouché à la mort du boss.
 */
public final class HumblerShrineBlock extends HorizontalDirectionalBlock {
	/** Vrai quand l'Imago dort encore dans son trou. */
	public static final BooleanProperty ASLEEP = BooleanProperty.create("asleep");

	/** Âmes à verser pour le réveiller. */
	public static final int COST = 50;
	/** Distance entre l'autel et le milieu du trou. */
	private static final int HOLE_DISTANCE = 28;
	/** On lit la hauteur de l'arène à cette distance de l'autel, à côté du trou. */
	private static final int GROUND_DISTANCE = 8;
	private static final int GROUND_SEARCH = 6;
	private static final double ALONE_RANGE = 64.0;

	public HumblerShrineBlock(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(ASLEEP, true));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, ASLEEP);
	}

	/** Posé à la main, il appelle l'Imago droit devant le joueur. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
			offer(state, serverLevel, pos, serverPlayer);
		}
		return InteractionResult.SUCCESS;
	}

	private static void offer(BlockState state, ServerLevel level, BlockPos pos, ServerPlayer player) {
		if (!state.getValue(ASLEEP)) {
			say(player, Component.translatable("block.fracturia.humbler_shrine.empty"));
			return;
		}
		if (level.getDifficulty() == Difficulty.PEACEFUL) {
			say(player, Component.translatable("block.fracturia.humbler_shrine.peaceful"));
			return;
		}
		int souls = Souls.get(player).souls();
		if (!player.isCreative() && souls < COST) {
			say(player, Component.translatable("block.fracturia.humbler_shrine.cost", COST, souls));
			level.playSound(null, pos, SoundEvents.SOUL_ESCAPE.value(), SoundSource.BLOCKS, 1.0F, 0.6F);
			return;
		}
		if (!wake(state, level, pos)) {
			return;
		}
		if (!player.isCreative()) {
			Souls.remove(player, COST);
		}
		level.setBlock(pos, state.setValue(ASLEEP, false), UPDATE_ALL);
		Vec3 top = Vec3.atCenterOf(pos).add(0.0, 0.6, 0.0);
		level.sendParticles(ParticleTypes.SOUL, top.x, top.y, top.z, 40, 0.3, 0.4, 0.3, 0.08);
		level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, top.x, top.y, top.z, 30, 0.3, 0.2, 0.3, 0.05);
		level.playSound(null, pos, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.BLOCKS, 2.0F, 0.6F);
		level.playSound(null, pos, SoundEvents.SOUL_ESCAPE.value(), SoundSource.BLOCKS, 3.0F, 0.5F);
	}

	private static void say(ServerPlayer player, Component message) {
		player.sendOverlayMessage(message);
	}

	/** Vrai si l'Imago a pu sortir de terre. */
	private static boolean wake(BlockState state, ServerLevel level, BlockPos pos) {
		Direction ahead = state.getValue(FACING);
		if (!level.getEntitiesOfClass(HumblerImago.class, new AABB(pos).inflate(ALONE_RANGE)).isEmpty()) {
			return false;
		}
		HumblerImago imago = FracturiaEntities.HUMBLER_IMAGO.create(level, EntitySpawnReason.TRIGGERED);
		if (imago == null) {
			return false;
		}
		BlockPos hole = pos.relative(ahead, HOLE_DISTANCE).atY(ground(level, pos.relative(ahead, GROUND_DISTANCE)));
		imago.snapTo(hole.getX() + 0.5, hole.getY(), hole.getZ() + 0.5, ahead.getOpposite().toYRot(), 0.0F);
		imago.finalizeSpawn(level, level.getCurrentDifficultyAt(hole), EntitySpawnReason.TRIGGERED, null);
		return level.addFreshEntity(imago);
	}

	/** La première couche d'air au-dessus du sol, un peu plus bas que l'autel. */
	private static int ground(ServerLevel level, BlockPos start) {
		BlockPos.MutableBlockPos pos = start.above().mutable();
		for (int i = 0; i < GROUND_SEARCH && level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty(); i++) {
			pos.move(Direction.DOWN);
		}
		return pos.getY();
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (state.getValue(ASLEEP) && random.nextInt(3) == 0) {
			level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, pos.getX() + 0.3 + 0.4 * random.nextDouble(), pos.getY() + 1.05, pos.getZ() + 0.3 + 0.4 * random.nextDouble(), 0.0, 0.01, 0.0);
		}
	}
}
