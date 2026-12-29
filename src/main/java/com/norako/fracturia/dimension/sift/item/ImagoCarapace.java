package com.norako.fracturia.dimension.sift.item;

import com.norako.fracturia.dimension.sift.entity.humbler_imago.FireWave;
import com.norako.fracturia.registry.FracturiaAttachments;
import com.norako.fracturia.registry.FracturiaItems;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.BlocksAttacks;

/** La Carapace de l'Imago : un bouclier qui lâche une onde de feu quand il bloque un coup. */
public final class ImagoCarapace {
	private static final int DURABILITY = 1200;
	/** Les mêmes réglages de blocage que le bouclier du jeu de base. */
	private static final float BLOCK_DELAY_SECONDS = 0.25F;

	/** Temps entre deux ondes, en ticks. */
	private static final long REST = 8 * 20;
	private static final double WAVE_SPEED = 0.5;
	private static final double WAVE_REACH = 6.0;
	private static final double WAVE_HEIGHT = 1.0;

	private ImagoCarapace() {
	}

	public static Item.Properties properties() {
		return SiftiteEquipment.withHint("item.fracturia.imago_carapace.hint")
			.durability(DURABILITY)
			.rarity(Rarity.EPIC)
			.fireResistant()
			.repairable(FracturiaItems.HUMBLER_CHITIN)
			.equippableUnswappable(EquipmentSlot.OFFHAND)
			.delayedComponent(DataComponents.BLOCKS_ATTACKS, context -> new BlocksAttacks(
				BLOCK_DELAY_SECONDS, 1.0F,
				List.of(new BlocksAttacks.DamageReduction(90.0F, Optional.empty(), 0.0F, 1.0F)),
				new BlocksAttacks.ItemDamageFunction(3.0F, 1.0F, 1.0F),
				Optional.of(context.getOrThrow(DamageTypeTags.BYPASSES_SHIELD)),
				Optional.of(SoundEvents.SHIELD_BLOCK),
				Optional.of(SoundEvents.SHIELD_BREAK)))
			.component(DataComponents.BREAK_SOUND, SoundEvents.SHIELD_BREAK);
	}

	public static void register() {
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damage, blocked) -> {
			if (blocked && entity instanceof Player player && player.getUseItem().is(FracturiaItems.IMAGO_CARAPACE) && player.level() instanceof ServerLevel level) {
				answer(level, player);
			}
		});
	}

	private static void answer(ServerLevel level, Player player) {
		long now = level.getGameTime();
		if (now < player.getAttachedOrElse(FracturiaAttachments.CARAPACE_READY_AT, 0L)) {
			return;
		}
		player.setAttached(FracturiaAttachments.CARAPACE_READY_AT, now + REST);
		FireWave.spread(level, player, victim -> isFoe(player, victim), player.position(), WAVE_SPEED, WAVE_REACH, WAVE_HEIGHT);
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BLAZE_SHOOT, player.getSoundSource(), 1.2F, 0.6F);
	}

	/** Les monstres, et toute créature qui s'en prend au joueur. Ni les autres joueurs, ni les animaux. */
	private static boolean isFoe(Player player, LivingEntity victim) {
		return victim.isAlive() && (victim instanceof Enemy || victim instanceof Mob mob && mob.getTarget() == player);
	}
}
