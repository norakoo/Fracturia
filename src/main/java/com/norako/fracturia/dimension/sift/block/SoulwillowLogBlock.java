package com.norako.fracturia.dimension.sift.block;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Bûche ou bois de Saulâme : une hache lui enlève son écorce.
 * La liste d'écorçage du jeu tient dans un seul fichier, que deux mods ne peuvent pas modifier ensemble : on s'en passe.
 */
public final class SoulwillowLogBlock extends RotatedPillarBlock {
	private final Supplier<Block> stripped;

	public SoulwillowLogBlock(Supplier<Block> stripped, BlockBehaviour.Properties properties) {
		super(properties);
		this.stripped = stripped;
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		if (!stack.is(ItemTags.AXES) || !player.mayBuild()) {
			return super.useItemOn(stack, state, level, pos, player, hand, hit);
		}
		BlockState bare = this.stripped.get().withPropertiesOf(state);
		level.playSound(player, pos, SoundEvents.AXE_STRIP.value(), SoundSource.BLOCKS, 1.0F, 1.0F);
		if (!level.isClientSide()) {
			level.setBlock(pos, bare, Block.UPDATE_ALL_IMMEDIATE);
			level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, bare));
			stack.hurtAndBreak(1, player, hand.asEquipmentSlot());
		}
		return InteractionResult.SUCCESS;
	}
}
