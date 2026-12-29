package com.norako.fracturia.dimension.sift.item;

import com.norako.fracturia.registry.FracturiaItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;

/** La Plume du Monarch : le joueur fonce droit devant lui et tranche ce qu'il traverse. */
public final class MonarchPlumeItem extends Item {
	private static final int DURABILITY = 600;
	private static final int REST = 8 * 20;

	public MonarchPlumeItem(Item.Properties properties) {
		super(properties);
	}

	public static Item.Properties properties() {
		return SiftiteEquipment.withHint("item.fracturia.monarch_plume.hint")
			.durability(DURABILITY)
			.rarity(Rarity.EPIC)
			.fireResistant()
			.repairable(FracturiaItems.SCULKER_CLAW);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (player.isPassenger() || player.isFallFlying()) {
			return InteractionResult.FAIL;
		}
		if (player instanceof ServerPlayer serverPlayer) {
			ItemStack stack = player.getItemInHand(hand);
			player.getCooldowns().addCooldown(stack, REST);
			PlumeDash.start(serverPlayer);
			stack.hurtAndBreak(1, player, hand);
		}
		return InteractionResult.SUCCESS;
	}
}
