package com.norako.fracturia.dimension.sift.item;

import com.norako.fracturia.dimension.sift.soul.BossHeart;
import com.norako.fracturia.dimension.sift.soul.SoulReserve;
import com.norako.fracturia.dimension.sift.soul.Souls;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;

/** Le Cœur d'un boss. Le premier de chaque boss agrandit la lanterne à âmes pour toujours, les suivants la remplissent. */
public final class BossHeartItem extends Item {
	private final BossHeart heart;

	public BossHeartItem(BossHeart heart, Item.Properties properties) {
		super(properties);
		this.heart = heart;
	}

	public static Item.Properties properties(BossHeart heart) {
		return SiftiteEquipment.withHint("item.fracturia.boss_heart.hint", heart.capacity()).rarity(Rarity.RARE).fireResistant();
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
			return InteractionResult.SUCCESS;
		}
		SoulReserve reserve = Souls.get(player);
		boolean grows = !reserve.hearts().contains(heart);
		if (!grows && reserve.souls() >= reserve.capacity()) {
			serverPlayer.sendOverlayMessage(Component.translatable("item.fracturia.boss_heart.full"));
			return InteractionResult.FAIL;
		}
		if (grows) {
			Souls.absorb(serverPlayer, heart);
			serverPlayer.sendOverlayMessage(Component.translatable("item.fracturia.boss_heart.grown", Souls.get(player).capacity()));
		} else {
			Souls.set(serverPlayer, reserve.capacity());
			serverPlayer.sendOverlayMessage(Component.translatable("item.fracturia.boss_heart.filled"));
		}
		glow(serverLevel, player, grows);
		player.getItemInHand(hand).consume(1, player);
		return InteractionResult.SUCCESS_SERVER;
	}

	private static void glow(ServerLevel level, Player player, boolean grows) {
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SCULK_CATALYST_BLOOM, player.getSoundSource(), 2.0F, grows ? 0.7F : 1.2F);
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_POWER_SELECT, player.getSoundSource(), 0.8F, grows ? 1.4F : 1.8F);
		level.sendParticles(ParticleTypes.SCULK_SOUL, player.getX(), player.getY() + 1.0, player.getZ(), grows ? 40 : 15, 0.5, 0.7, 0.5, 0.04);
		level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + 1.0, player.getZ(), grows ? 30 : 10, 0.3, 0.6, 0.3, 0.06);
	}
}
